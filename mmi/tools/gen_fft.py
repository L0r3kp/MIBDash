import os
import math
N=512
cos=[int(round(math.cos(2*math.pi*k/N)*16384)) for k in range(N//2)]
sin=[int(round(-math.sin(2*math.pi*k/N)*16384)) for k in range(N//2)]
han=[int(round((0.5-0.5*math.cos(2*math.pi*n/(N-1)))*16384)) for n in range(N)]
def arr(n,a):
    s='    static final int[] %s = {\n' % n
    for i in range(0,len(a),16): s+='        '+', '.join(map(str,a[i:i+16]))+',\n'
    return s+'    };\n'
src='''package local.mibdash;

/*
 * MIBDash 1.0-beta4a: 512-point FFT in integers for the VU spectrum (Vu).
 * Tables generated (tools/gen_fft.py): no java.lang.Math on the unit.
 * Q14 fixed point; each stage halves the values, so nothing overflows.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class VuFft {
    static final int N = 512;
    static final int LOG2N = 9;
%s%s%s
    private VuFft() {
    }

    /* In place: re/im (re = windowed samples, im = 0). Result scaled by 1/N. */
    static void fft(int[] re, int[] im) {
        // bit reversal
        for (int i = 1, j = 0; i < N; i++) {
            int bit = N >> 1;
            for (; (j & bit) != 0; bit >>= 1) {
                j ^= bit;
            }
            j ^= bit;
            if (i < j) {
                int t = re[i];
                re[i] = re[j];
                re[j] = t;
                t = im[i];
                im[i] = im[j];
                im[j] = t;
            }
        }
        for (int len = 2; len <= N; len <<= 1) {
            int half = len >> 1;
            int step = N / len;
            for (int i = 0; i < N; i += len) {
                for (int k = 0; k < half; k++) {
                    int c = COS[k * step];
                    int s = SIN[k * step];
                    int a = i + k;
                    int b = a + half;
                    int tr = (re[b] * c - im[b] * s) >> 14;
                    int ti = (re[b] * s + im[b] * c) >> 14;
                    int ur = re[a];
                    int ui = im[a];
                    re[a] = (ur + tr) >> 1;
                    im[a] = (ui + ti) >> 1;
                    re[b] = (ur - tr) >> 1;
                    im[b] = (ui - ti) >> 1;
                }
            }
        }
    }
}
''' % (arr('COS',cos),arr('SIN',sin),arr('HANN',han))
open(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'src', 'local', 'mibdash', 'VuFft.java'),'w').write(src)
