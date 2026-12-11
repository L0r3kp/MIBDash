package local.mibdash;

import de.audi.atip.hmi.event.RunnableEvent;
import de.audi.tghu.hmi.view.AbstractWidget;
import de.audi.tghu.hmi.view.HWGManager;
import de.audi.tghu.hmi.view.InitializationContext;
import de.audi.tghu.hmi.view.RedrawContext;
import de.audi.tghu.hmi.view.ScreenWidget;
import fi.hybrid.a2dg.Graphics2D;
import fi.hybrid.hwg.Bitmap;
import fi.hybrid.hwg.Composite;

/*
 * MIBDash 1.0-beta4a: the VU spectrum bars, one more widget on the Media
 * "Now playing" screen (20094). Compiled against the unit's own lsd.jar.
 *
 * Everything that touches the screen runs on the HMI's own thread: Vu's
 * thread only stores the levels and posts a RunnableEvent (as the Media and
 * navigation code do); at most one is waiting at a time.
 * Drawing as the HMI draws its dark layer (HWGManager.initializeDarkLayer):
 * 1x1 bitmaps cleared to a colour and scaled to the bar size, in one
 * composite of our own under the screen's container composite 1, where the
 * screen's own widgets are.
 * Every call is in try/catch: an error is counted (Vu stops at 3), never
 * passed into the HMI. Only plain getters and add/remove of this one widget.
 *
 * Position from the screen's layout (MediaScreenBag4, screen 20094) and a
 * photo: title lines end at y 240, the play bar starts at y 308-318, the
 * cover art starts at x 571. Confirmed on the car 5.12 (video).
 */
public final class VuBars extends AbstractWidget implements Vu.Hook {
    static final int ORANGE = 0xFFF0A030;
    static final int CAP = 0xFFE6E6E6;
    static final int CAP_H = 3;
    static final int CAP_GAP = 2;
    /* under the title lines, from the left to the cover: x, y, w, h, bar, gap */
    static final int[] AREA = {44, 250, 512, 54, 44, 8};

    private final int[] lv = new int[Vu.BARS];
    private final int[] pk = new int[Vu.BARS];
    private final int[] curLv = new int[Vu.BARS];
    private final int[] curPk = new int[Vu.BARS];
    private Object screen;
    private boolean posted;
    private boolean hideWanted;
    private volatile int errors;

    /* HMI thread only */
    private ScreenWidget attached;
    private boolean built;
    private Bitmap[] bar;
    private Bitmap[] cap;

    private final Runnable apply = new Runnable() {
        public void run() {
            boolean hideNow;
            Object sc;
            synchronized (lv) {
                posted = false;
                hideNow = hideWanted;
                hideWanted = false;
                sc = screen;
                System.arraycopy(lv, 0, curLv, 0, Vu.BARS);
                System.arraycopy(pk, 0, curPk, 0, Vu.BARS);
            }
            try {
                if (hideNow) {
                    detach();
                } else {
                    show(sc);
                }
            } catch (Throwable t) {
                errors++;
                Vu.line("bars error: ".concat(String.valueOf(t)));
                try {
                    detach();
                } catch (Throwable t2) {
                    // ignore
                }
            }
        }
    };

    public VuBars() {
        setDepth(60);
        setWidgetName("MIBDashVU");
    }

    protected int getCompositeCount() {
        return 1;
    }

    /* ------------------------------------------------ Vu's thread */

    public void frame(Object sc, int[] level, int[] peak) {
        synchronized (lv) {
            screen = sc;
            System.arraycopy(level, 0, lv, 0, Vu.BARS);
            System.arraycopy(peak, 0, pk, 0, Vu.BARS);
            if (posted) {
                return;
            }
            posted = true;
        }
        post();
    }

    public void hide() {
        synchronized (lv) {
            hideWanted = true;
            if (posted) {
                return;
            }
            posted = true;
        }
        post();
    }

    public int errors() {
        return errors;
    }

    private void post() {
        try {
            AbstractWidget.framework.getHMIService().getEventDispatcher().postEvent(new RunnableEvent(apply));
        } catch (Throwable t) {
            synchronized (lv) {
                posted = false;
            }
            errors++;
            Vu.line("bars: post failed: ".concat(String.valueOf(t)));
        }
    }

    /* ------------------------------------------------ HMI thread */

    private void show(Object sc) {
        if (!(sc instanceof ScreenWidget)) {
            return;
        }
        ScreenWidget s = (ScreenWidget) sc;
        if (s != attached) {
            detach();
            s.add(this);
            attached = s;
            built = false;
            if (s.isConnected() && s.getInitContext() != null) {
                connected(s.getInitContext());
            }
            Vu.line("bars added to the screen");
        }
        if (terminal == null || !s.isConnected()) {
            return;
        }
        build();
        update();
        setInvalid(true);
        s.doCheckedRepaint();
    }

    private void detach() {
        ScreenWidget s = attached;
        if (s == null) {
            return;
        }
        attached = null;
        if (terminal != null) {
            freeComposites();
        }
        built = false;
        s.remove(this);
        if (s.isConnected()) {
            s.doCheckedRepaint();
        }
        Vu.line("bars taken off the screen");
    }

    /* The screen (re)connects us: our composite goes under its container 1. */
    public void connected(InitializationContext ctx) {
        super.connected(ctx);
        parentCompositeID = 1;
        built = false;
    }

    public void disconnecting() {
        super.disconnecting();
        built = false;
    }

    public void render(RedrawContext ctx) {
        // drawn in show(); nothing to do here
    }

    private Bitmap solid(HWGManager hwg, int colour) {
        Bitmap b = hwg.getTexture(1, 1, 1, 8);
        Graphics2D g = Graphics2D.getInstance();
        g.bindTarget(b);
        g.clear(colour);
        g.releaseTarget();
        return b;
    }

    private void build() {
        if (built && composites[0] != null) {
            return;
        }
        HWGManager hwg = terminal.getHWGManager();
        if (composites[0] != null) {
            freeComposites();
        }
        if (bar == null) {
            bar = new Bitmap[Vu.BARS];
            cap = new Bitmap[Vu.BARS];
            for (int i = 0; i < Vu.BARS; i++) {
                bar[i] = solid(hwg, ORANGE);
                cap[i] = solid(hwg, CAP);
            }
        }
        int[] g = AREA;
        setBounds(g[0], g[1], g[2], g[3]);
        Composite c = hwg.getComposite(g[2], g[3]);
        c.setPosition(g[0], g[1]);
        hwg.addDrawable(c, depth, parentCompositeID);
        int n = 0;
        for (int i = 0; i < Vu.BARS; i++) {
            c.addDrawable(bar[i], n++);
            c.addDrawable(cap[i], n++);
        }
        composites[0] = c;
        built = true;
    }

    private void update() {
        int[] g = AREA;
        int h = g[3];
        int bw = g[4];
        int step = g[4] + g[5];
        int x0 = (g[2] - (Vu.BARS * step - g[5])) / 2;
        int room = h - CAP_H - CAP_GAP;
        for (int i = 0; i < Vu.BARS; i++) {
            int x = x0 + i * step;
            int bh = curLv[i] * room / Vu.SCALE;
            if (bh < 1) {
                bar[i].setOpacity(0.0F);
                bar[i].setScale(bw, 1);
                bar[i].setPosition(x, h - 1);
            } else {
                bar[i].setOpacity(1.0F);
                bar[i].setScale(bw, bh);
                bar[i].setPosition(x, h - bh);
            }
            int ph = curPk[i] * room / Vu.SCALE;
            cap[i].setScale(bw, CAP_H);
            cap[i].setPosition(x, h - ph - CAP_GAP - CAP_H);
            cap[i].setOpacity(ph < 1 ? 0.0F : 1.0F);
        }
    }
}
