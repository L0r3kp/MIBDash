package local.mibdash;

/*
 * Small H.264 writer for the live page, Baseline profile, CAVLC, no
 * compression of its own:
 *   idr(): the whole picture as I_PCM macroblocks (raw samples), about 365 KB;
 *   p():   only the 16x16 blocks that changed since the last picture, as
 *          I_PCM; every other block is P_Skip (copied from the last picture).
 *          A changing number is a few KB.
 * Every picture ends with an access unit delimiter, so the player's parser
 * hands it to the decoder at once instead of waiting for the next picture.
 * Deblocking is off, so a skipped block is an exact copy.
 *
 * 800x298 is coded as 50x19 macroblocks (800x304), the bottom 6 rows cropped.
 * Input: YUV 4:2:0, 800x304, Y then Cb then Cr, limited range (BT.709 tv).
 * The output buffer is reused: write out()[0..length) before the next call.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class H264 {
    static final int W = 800;
    static final int H = 304;
    static final int MBW = W / 16;
    static final int MBH = H / 16;
    static final int Y_SIZE = W * H;
    static final int C_SIZE = (W / 2) * (H / 2);
    static final int FRAME_SIZE = Y_SIZE + 2 * C_SIZE;
    private static final int MAX_NAL = FRAME_SIZE + MBW * MBH * 8 + 1024;

    private final byte[] rbsp = new byte[MAX_NAL];
    /* Samples are 16..240, so emulation prevention only touches the headers. */
    private final byte[] out = new byte[MAX_NAL + 16 * 1024];
    private final byte[] ref = new byte[FRAME_SIZE];
    private boolean haveRef;
    private int frameNum;
    private int idrId;
    private int changed;

    private byte[] buf;
    private int pos;
    private int bitBuf;
    private int bitCount;

    /* The PC simulator (sim/) shows the last encoder's reference picture,
     * which is exactly what the player has. Unused on the unit. */
    static volatile H264 last;

    H264() {
        last = this;
    }

    byte[] out() {
        return out;
    }

    /* Blocks coded in the last picture (all of them for an IDR). */
    int changedBlocks() {
        return changed;
    }

    /* SPS, PPS, IDR slice, AUD. Returns the length in out(). */
    int idr(byte[] yuv) {
        int o = 0;
        o = nal(o, 0x67, sps());
        o = nal(o, 0x68, pps());
        o = nal(o, 0x65, slice(yuv, true));
        o = aud(o);
        System.arraycopy(yuv, 0, ref, 0, FRAME_SIZE);
        haveRef = true;
        frameNum = 1;
        return o;
    }

    /* P slice with only the changed blocks, AUD. IDR if there is no reference yet. */
    int p(byte[] yuv) {
        if (!haveRef) {
            return idr(yuv);
        }
        int o = nal(0, 0x41, slice(yuv, false));
        o = aud(o);
        frameNum = (frameNum + 1) & 15;
        return o;
    }

    /* The last picture as the player has it (for a slide's first frame). */
    byte[] ref() {
        return haveRef ? ref : null;
    }

    /* Slide inside a window: yuv is the new picture, where the window
     * (macroblocks wx0..wx1-1, wy0..wy1-1) holds the last picture's window
     * moved by dy pixels (dy > 0: down, dy < 0: up; even, so chroma moves
     * by whole samples too) with
     * the incoming rows filled in. Window blocks whose source lies inside the
     * window are P_L0_16x16 blocks with vector (0, dy) and no residual (an
     * exact copy); the incoming rows are I_PCM. Outside the window, unchanged
     * blocks stay (vector 0, mostly P_Skip) and changed ones are I_PCM.
     * A few KB per picture. Returns the length in out(). */
    int slide(byte[] yuv, int wx0, int wy0, int wx1, int wy1, int dy) {
        if (!haveRef) {
            return idr(yuv);
        }
        int o = nal(0, 0x41, motionSlice(yuv, wx0, wy0, wx1, wy1, dy));
        o = aud(o);
        frameNum = (frameNum + 1) & 15;
        System.arraycopy(yuv, 0, ref, 0, FRAME_SIZE);
        return o;
    }

    /* Per macroblock of a motion picture: intra (I_PCM), vector in quarter samples. */
    private final boolean[] mbIntra = new boolean[MBW * MBH];
    private final int[] mbMvx = new int[MBW * MBH];
    private final int[] mbMvy = new int[MBW * MBH];
    /* Neighbour scratch: available, reference (0 or -1), vector. */
    private boolean nAv;
    private int nRef;
    private int nX;
    private int nY;
    private int predX;
    private int predY;

    private int motionSlice(byte[] yuv, int wx0, int wy0, int wx1, int wy1, int dy) {
        start(rbsp);
        ue(0);                         // first_mb_in_slice
        ue(5);                         // slice_type P
        ue(0);                         // pic_parameter_set_id
        u(4, frameNum);                // frame_num
        u(1, 0);                       // num_ref_idx_active_override_flag
        u(1, 0);                       // ref_pic_list_modification_flag_l0
        u(1, 0);                       // adaptive_ref_pic_marking_mode_flag
        se(0);                         // slice_qp_delta
        ue(1);                         // deblocking off
        int top = wy0 * 16;
        int bottom = wy1 * 16;
        int skip = 0;
        changed = 0;
        for (int my = 0; my < MBH; my++) {
            for (int mx = 0; mx < MBW; mx++) {
                int i = my * MBW + mx;
                boolean inside = mx >= wx0 && mx < wx1 && my >= wy0 && my < wy1;
                boolean intra;
                int vy = 0;
                if (inside) {
                    int src = my * 16 - dy;   // first row this block's content came from
                    intra = src < top || src + 16 > bottom;
                    vy = -dy * 4;
                } else {
                    intra = !same(yuv, mx, my);
                }
                mbIntra[i] = intra;
                mbMvx[i] = 0;
                mbMvy[i] = intra ? 0 : vy;
                if (!intra) {
                    skipVector(mx, my);
                    if (predX == 0 && predY == vy) {
                        skip++;            // P_Skip gives exactly this vector
                        continue;
                    }
                }
                ue(skip);              // mb_skip_run
                skip = 0;
                if (intra) {
                    ue(30);            // I_PCM in a P slice
                    align();
                    pcm(yuv, mx, my);
                    changed++;
                    continue;
                }
                ue(0);                 // P_L0_16x16, one reference: no ref_idx
                predict(mx, my);
                se(0 - predX);         // mvd x
                se(vy - predY);        // mvd y
                ue(0);                 // coded_block_pattern 0: no residual
            }
        }
        if (skip > 0) {
            ue(skip);
        }
        return trailing();
    }

    /* Neighbour (x, y) into nAv, nRef, nX, nY (8.4.1.3.2): unavailable or
     * intra give reference -1 and vector 0. */
    private void neighbour(int x, int y) {
        nAv = x >= 0 && x < MBW && y >= 0;
        if (!nAv || mbIntra[y * MBW + x]) {
            nRef = -1;
            nX = 0;
            nY = 0;
            return;
        }
        nRef = 0;
        nX = mbMvx[y * MBW + x];
        nY = mbMvy[y * MBW + x];
    }

    /* Vector prediction for a 16x16 block (8.4.1.3) into predX, predY. */
    private void predict(int mx, int my) {
        neighbour(mx - 1, my);
        boolean aAv = nAv;
        int ra = nRef;
        int ax = nX;
        int ay = nY;
        neighbour(mx, my - 1);
        boolean bAv = nAv;
        int rb = nRef;
        int bx = nX;
        int by = nY;
        neighbour(mx + 1, my - 1);
        if (!nAv) {
            neighbour(mx - 1, my - 1);   // C not available: D
        }
        boolean cAv = nAv;
        int rc = nRef;
        int cx = nX;
        int cy = nY;
        if (!bAv && !cAv && aAv) {
            rb = ra;
            bx = ax;
            by = ay;
            rc = ra;
            cx = ax;
            cy = ay;
        }
        int same = (ra == 0 ? 1 : 0) + (rb == 0 ? 1 : 0) + (rc == 0 ? 1 : 0);
        if (same == 1) {
            if (ra == 0) {
                predX = ax;
                predY = ay;
            } else if (rb == 0) {
                predX = bx;
                predY = by;
            } else {
                predX = cx;
                predY = cy;
            }
            return;
        }
        predX = median(ax, bx, cx);
        predY = median(ay, by, cy);
    }

    /* The vector a P_Skip block would get (8.4.1.1) into predX, predY. */
    private void skipVector(int mx, int my) {
        neighbour(mx - 1, my);
        boolean aAv = nAv;
        boolean aZero = nRef == 0 && nX == 0 && nY == 0;
        neighbour(mx, my - 1);
        boolean bAv = nAv;
        boolean bZero = nRef == 0 && nX == 0 && nY == 0;
        if (!aAv || !bAv || aZero || bZero) {
            predX = 0;
            predY = 0;
            return;
        }
        predict(mx, my);
    }

    private static int median(int a, int b, int c) {
        int lo = a < b ? a : b;
        int hi = a < b ? b : a;
        return c < lo ? lo : c > hi ? hi : c;
    }

    private int sps() {
        start(rbsp);
        u(8, 66);          // profile_idc: Baseline
        u(8, 0xC0);        // constraint_set0 and set1
        u(8, 31);          // level 3.1
        ue(0);             // seq_parameter_set_id
        ue(0);             // log2_max_frame_num_minus4: frame_num 0..15
        ue(2);             // pic_order_cnt_type
        ue(1);             // max_num_ref_frames
        u(1, 0);           // gaps_in_frame_num_value_allowed_flag
        ue(MBW - 1);
        ue(MBH - 1);
        u(1, 1);           // frame_mbs_only_flag
        u(1, 1);           // direct_8x8_inference_flag
        u(1, 1);           // frame_cropping_flag
        ue(0);
        ue(0);
        ue(0);
        ue(3);             // bottom: 3 x 2 rows = 6 -> 298
        u(1, 1);           // vui_parameters_present_flag
        u(1, 0);           // aspect_ratio_info_present_flag
        u(1, 0);           // overscan_info_present_flag
        u(1, 1);           // video_signal_type_present_flag
        u(3, 5);           // video_format: unspecified
        u(1, 0);           // video_full_range_flag: tv range
        u(1, 1);           // colour_description_present_flag
        u(8, 1);           // BT.709 primaries
        u(8, 1);           // BT.709 transfer
        u(8, 1);           // BT.709 matrix
        u(1, 0);           // chroma_loc_info_present_flag
        u(1, 0);           // timing_info_present_flag
        u(1, 0);           // nal_hrd_parameters_present_flag
        u(1, 0);           // vcl_hrd_parameters_present_flag
        u(1, 0);           // pic_struct_present_flag
        u(1, 0);           // bitstream_restriction_flag
        return trailing();
    }

    private int pps() {
        start(rbsp);
        ue(0);             // pic_parameter_set_id
        ue(0);             // seq_parameter_set_id
        u(1, 0);           // entropy_coding_mode_flag: CAVLC
        u(1, 0);           // bottom_field_pic_order_in_frame_present_flag
        ue(0);             // num_slice_groups_minus1
        ue(0);             // num_ref_idx_l0_default_active_minus1
        ue(0);             // num_ref_idx_l1_default_active_minus1
        u(1, 0);           // weighted_pred_flag
        u(2, 0);           // weighted_bipred_idc
        se(0);             // pic_init_qp_minus26
        se(0);             // pic_init_qs_minus26
        se(0);             // chroma_qp_index_offset
        u(1, 1);           // deblocking_filter_control_present_flag
        u(1, 0);           // constrained_intra_pred_flag
        u(1, 0);           // redundant_pic_cnt_present_flag
        return trailing();
    }

    private int slice(byte[] yuv, boolean idr) {
        start(rbsp);
        ue(0);                         // first_mb_in_slice
        ue(idr ? 7 : 5);               // slice_type: I or P, whole picture
        ue(0);                         // pic_parameter_set_id
        u(4, idr ? 0 : frameNum);      // frame_num
        if (idr) {
            ue(idrId & 1);             // idr_pic_id, alternating
            idrId++;
        } else {
            u(1, 0);                   // num_ref_idx_active_override_flag
            u(1, 0);                   // ref_pic_list_modification_flag_l0
        }
        if (idr) {
            u(1, 0);                   // no_output_of_prior_pics_flag
            u(1, 0);                   // long_term_reference_flag
        } else {
            u(1, 0);                   // adaptive_ref_pic_marking_mode_flag
        }
        se(0);                         // slice_qp_delta
        ue(1);                         // disable_deblocking_filter_idc: off
        int skip = 0;
        changed = 0;
        for (int my = 0; my < MBH; my++) {
            for (int mx = 0; mx < MBW; mx++) {
                if (!idr && same(yuv, mx, my)) {
                    skip++;
                    continue;
                }
                if (!idr) {
                    ue(skip);          // mb_skip_run
                    skip = 0;
                }
                ue(idr ? 25 : 30);     // mb_type I_PCM (I slice: 25, P slice: 5 + 25)
                align();
                pcm(yuv, mx, my);
                changed++;
            }
        }
        if (!idr && skip > 0) {
            ue(skip);
        }
        return trailing();
    }

    /* Copy one macroblock's samples into the stream and into the reference. */
    private void pcm(byte[] yuv, int mx, int my) {
        int base = my * 16 * W + mx * 16;
        for (int r = 0; r < 16; r++) {
            int s = base + r * W;
            System.arraycopy(yuv, s, buf, pos, 16);
            System.arraycopy(yuv, s, ref, s, 16);
            pos += 16;
        }
        int cw = W / 2;
        int cb = Y_SIZE + my * 8 * cw + mx * 8;
        for (int r = 0; r < 8; r++) {
            int s = cb + r * cw;
            System.arraycopy(yuv, s, buf, pos, 8);
            System.arraycopy(yuv, s, ref, s, 8);
            pos += 8;
        }
        int cr = cb + C_SIZE;
        for (int r = 0; r < 8; r++) {
            int s = cr + r * cw;
            System.arraycopy(yuv, s, buf, pos, 8);
            System.arraycopy(yuv, s, ref, s, 8);
            pos += 8;
        }
    }

    private boolean same(byte[] yuv, int mx, int my) {
        int base = my * 16 * W + mx * 16;
        for (int r = 0; r < 16; r++) {
            int s = base + r * W;
            for (int c = 0; c < 16; c++) {
                if (yuv[s + c] != ref[s + c]) {
                    return false;
                }
            }
        }
        int cw = W / 2;
        int cb = Y_SIZE + my * 8 * cw + mx * 8;
        for (int r = 0; r < 8; r++) {
            int s = cb + r * cw;
            int t = s + C_SIZE;
            for (int c = 0; c < 8; c++) {
                if (yuv[s + c] != ref[s + c] || yuv[t + c] != ref[t + c]) {
                    return false;
                }
            }
        }
        return true;
    }

    /* Start code, header byte, payload with emulation prevention. */
    private int nal(int o, int header, int len) {
        out[o++] = 0;
        out[o++] = 0;
        out[o++] = 0;
        out[o++] = 1;
        out[o++] = (byte) header;
        int zeros = 0;
        for (int i = 0; i < len; i++) {
            int v = rbsp[i] & 0xff;
            if (zeros >= 2 && v <= 3) {
                out[o++] = 3;
                zeros = 0;
            }
            out[o++] = (byte) v;
            zeros = v == 0 ? zeros + 1 : 0;
        }
        return o;
    }

    /* Access unit delimiter: the picture before it is complete. */
    private int aud(int o) {
        out[o++] = 0;
        out[o++] = 0;
        out[o++] = 0;
        out[o++] = 1;
        out[o++] = 0x09;
        out[o++] = (byte) 0xF0;
        return o;
    }

    /* ---------------------------------------------------------- bit writer */

    private void start(byte[] b) {
        buf = b;
        pos = 0;
        bitBuf = 0;
        bitCount = 0;
    }

    private void u(int n, int v) {
        for (int i = n - 1; i >= 0; i--) {
            bitBuf = (bitBuf << 1) | ((v >> i) & 1);
            if (++bitCount == 8) {
                buf[pos++] = (byte) bitBuf;
                bitBuf = 0;
                bitCount = 0;
            }
        }
    }

    private void ue(int v) {
        int x = v + 1;
        int len = 0;
        for (int t = x; t > 1; t >>= 1) {
            len++;
        }
        u(len, 0);
        u(len + 1, x);
    }

    private void se(int v) {
        ue(v <= 0 ? -2 * v : 2 * v - 1);
    }

    private void align() {
        while (bitCount != 0) {
            u(1, 0);
        }
    }

    private int trailing() {
        u(1, 1);
        align();
        return pos;
    }
}
