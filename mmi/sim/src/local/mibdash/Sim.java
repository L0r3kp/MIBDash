package local.mibdash;

import de.audi.atip.base.IFrameworkAccess;
import de.audi.atip.hmi.HMIService;
import de.audi.atip.hmi.event.EventDispatcherAdmin;
import de.audi.atip.hmi.event.KeyEvent;
import de.audi.atip.hmi.event.WheelButtonEvent;
import de.esolutions.fw.util.commons.job.BaseJobFilter;
import de.esolutions.fw.util.commons.job.IJobFilter;
import de.esolutions.fw.util.commons.job.Job;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;

/*
 * MIBDash PC simulator: the real MIBDash code (menu, screens, encoder) on a
 * laptop. The window shows the cluster's NAV window as the player would draw
 * it (the encoder's reference picture), the keyboard stands in for the
 * steering wheel, and a fake MIBDash OBD module sends live values from the
 * sliders over UDP, exactly as the real one does over Wi-Fi.
 *
 *   Up / Down    roller step          Enter       roller click
 *   Space (hold) roller hold          Backspace   list button (back)
 *
 * Only for the PC (Java 8+); never on the unit. Files go to the folder given
 * by -Dmibdash.root (default ./dane).
 */
public final class Sim {
    static final int W = 800, H = 298, SCALE_PCT = 150;

    static volatile IJobFilter filter;
    static final BufferedImage img = new BufferedImage(W, H, BufferedImage.TYPE_INT_RGB);
    static volatile boolean menuShown;
    static JPanel view;
    static JLabel status;

    // fake module values
    static volatile boolean moduleOn = true, autoDrive;
    static volatile int rpm = 850, spd = 0, oil = 90, cool = 88, gbx = 70, bst = 0, volt = 1410,
            soot = 120, fill = 45, egt1 = 220, regen = 0, regt = 0;

    public static void main(String[] args) throws Exception {
        String root = System.getProperty("mibdash.root");
        if (root == null) {
            root = new File("dane").getAbsolutePath();
            System.setProperty("mibdash.root", root);
        }
        new File(root, "mnt/persist/mibdash").mkdirs();
        new File(root, "tmp").mkdirs();
        if (!new File(root, "mnt/persist/mibdash/font.bin").exists()) {
            JOptionPane.showMessageDialog(null, "Brak plikow ekranow w " + root + "/mnt/persist/mibdash (font.bin, skin*.yuv.gz).");
            return;
        }
        SwingUtilities.invokeAndWait(Sim::buildUi);
        startModule();
        Menu.simPlayer = Sim::startViewer;
        final EventDispatcherAdmin admin = new EventDispatcherAdmin() {
            public void addEventFilter(IJobFilter f) { filter = f; }
            public void removeEventFilter(IJobFilter f) { filter = null; }
        };
        final HMIService hmi = () -> admin;
        de.audi.tghu.development.hmi.HMIActivator.FW = (IFrameworkAccess) () -> hmi;
        // the menu is on as soon as the module is heard; switch it on here too
        new FileOutputStream(Menu.ENABLE).close();
        new de.audi.tghu.development.Activator().start(null);
        say("MIBDash uruchomiony. Przytrzymaj Spacje, zeby otworzyc menu.");
        final String obdLog = Obd.LOG;
        new Thread(() -> {
            sleep(4000);
            if (!new File(obdLog).exists() || new File(obdLog).length() == 0)
                say("UWAGA: MIBDash nie odbiera danych z udawanego modulu (port UDP " + Obd.PORT + "). Szczegoly: dane\\tmp i dane\\mnt\\persist\\mibdash\\probe.log");
        }).start();
    }

    // ---------------------------------------------------------------- keys

    static void send(final Object o) {
        IJobFilter f = filter;
        if (f == null) return;
        ((BaseJobFilter) f).enqueue(new Job() { public Object getPayload() { return o; } }, 0);
    }

    static long pressAt;
    static volatile boolean held;
    static volatile int releaseSeq;

    static boolean key(java.awt.event.KeyEvent e) {
        int k = e.getKeyCode();
        boolean down = e.getID() == java.awt.event.KeyEvent.KEY_PRESSED;
        boolean up = e.getID() == java.awt.event.KeyEvent.KEY_RELEASED;
        switch (k) {
            case java.awt.event.KeyEvent.VK_UP:
            case java.awt.event.KeyEvent.VK_DOWN:
                if (down) send(new WheelButtonEvent(k == java.awt.event.KeyEvent.VK_DOWN ? 1 : 0));
                return true;
            case java.awt.event.KeyEvent.VK_ENTER:
                if (down && !held) {
                    held = true;
                    send(new KeyEvent(10401, 20, 4));
                    new Thread(() -> { sleep(120); send(new KeyEvent(10402, 20, 4)); held = false; }).start();
                }
                return true;
            case java.awt.event.KeyEvent.VK_SPACE:
                // Linux key repeat sends release+press pairs: a release counts only
                // when no new press follows within 60 ms
                if (down) {
                    releaseSeq++;
                    if (!held) { held = true; pressAt = System.currentTimeMillis(); send(new KeyEvent(10401, 20, 4)); }
                }
                if (up && held) {
                    final int seq = ++releaseSeq;
                    new Thread(() -> {
                        sleep(60);
                        if (seq == releaseSeq && held) { held = false; send(new KeyEvent(10402, 20, 4)); }
                    }).start();
                }
                return true;
            case java.awt.event.KeyEvent.VK_BACK_SPACE:
            case java.awt.event.KeyEvent.VK_ESCAPE:
                if (down) {
                    send(new KeyEvent(10401, 19, 4));
                    new Thread(() -> { sleep(100); send(new KeyEvent(10402, 19, 4)); }).start();
                }
                return true;
            default:
                return false;
        }
    }

    // -------------------------------------------------------------- viewer

    /* Called by Menu instead of menu.sh start: connect like the player does. */
    static void startViewer() {
        Thread t = new Thread(() -> {
            Socket s = null;
            for (int i = 0; i < 40 && s == null; i++) {
                try { s = new Socket("127.0.0.1", Menu.PORT); } catch (IOException e) { sleep(50); }
            }
            if (s == null) { say("Menu nie wystawilo obrazu (port " + Menu.PORT + ")."); return; }
            menuShown = true;
            say("Menu otwarte.");
            try (InputStream in = s.getInputStream()) {
                byte[] b = new byte[65536];
                long last = 0;
                while (in.read(b) >= 0) {
                    long now = System.currentTimeMillis();
                    if (now - last >= 15) { last = now; grab(); }
                }
            } catch (IOException e) {
                // closed
            }
            grab();
            menuShown = false;
            say("Menu zamkniete - na liczniku mapa.");
            view.repaint();
        }, "sim-viewer");
        t.setDaemon(true);
        t.start();
    }

    /* The encoder's reference = the picture the player shows. YUV 4:2:0, BT.709 limited. */
    static void grab() {
        H264 e = H264.last;
        byte[] yuv = e == null ? null : e.ref();
        if (yuv == null) return;
        int cw = H264.W / 2;
        int[] row = new int[W];
        synchronized (img) {
            for (int y = 0; y < H; y++) {
                for (int x = 0; x < W; x++) {
                    int Y = (yuv[y * H264.W + x] & 255) - 16;
                    int ci = (y / 2) * cw + x / 2;
                    int Cb = (yuv[H264.Y_SIZE + ci] & 255) - 128;
                    int Cr = (yuv[H264.Y_SIZE + H264.C_SIZE + ci] & 255) - 128;
                    double yy = 1.164 * Y;
                    int r = clamp(yy + 1.793 * Cr), g = clamp(yy - 0.213 * Cb - 0.533 * Cr), bl = clamp(yy + 2.112 * Cb);
                    row[x] = (r << 16) | (g << 8) | bl;
                }
                img.setRGB(0, y, W, 1, row, 0, W);
            }
        }
        view.repaint();
    }

    static int clamp(double v) { return v < 0 ? 0 : v > 255 ? 255 : (int) v; }

    // ---------------------------------------------------------- fake module

    static void startModule() throws Exception {
        final DatagramSocket sock = new DatagramSocket(Obd.ESP_PORT, InetAddress.getByName("127.0.0.1"));
        final InetSocketAddress mmi = new InetSocketAddress("127.0.0.1", Obd.PORT);
        Thread tx = new Thread(() -> {
            int n = 0;
            long tripAt = 0;
            double phase = 0;
            while (true) {
                sleep(200);
                if (autoDrive) {
                    phase += 0.02;
                    int target = (int) (60 + 55 * Math.sin(phase));
                    spd += Integer.signum(target - spd) * 2;
                    rpm = 900 + spd * 18 + (int) (200 * Math.sin(phase * 7));
                    bst = Math.max(0, (int) (12 * Math.sin(phase * 3)));
                    SwingUtilities.invokeLater(Sim::syncSliders);
                }
                if (!moduleOn) continue;
                n++;
                String regenKey = regen == 3 ? "regen=2 regt=0" : "regen=" + regen + " regt=" + (regen == 2 ? 1 : 0);
                String m = "CMD1 n=" + n + " menu=on fw=SYMULATOR ecu=1 cool=" + cool + " oil=" + oil + " rpm=" + rpm
                        + " spd=" + spd + " dpfdp=" + (5 + spd / 4) + " fill=" + fill + " " + regenKey + " regp=" + (regen >= 2 ? 40 : 0)
                        + " dpfavg=253 egt1=" + egt1 + " egt2=" + (egt1 - 30) + " volt=" + volt + " gbx=" + gbx
                        + " sootc=" + soot + " soots=" + (soot * 2 / 3) + " dpfkm=" + (regen >= 2 ? 0 : 180)
                        + " dpft=" + (regen >= 2 ? 1 : 240) + " bst=" + bst + " iat=8 iat2=34";
                send(sock, mmi, m);
                long now = System.currentTimeMillis();
                if (now - tripAt > 10000) {
                    tripAt = now;
                    send(sock, mmi, "TRIP1 id=1 dist=12345 time=900 fuel=980 vmax=" + Math.max(spd, 128)
                            + " bst=1640 rpm=3900 oil=" + oil + " gbx=" + gbx + " regen=" + (regen >= 2 ? 300 : 0));
                }
            }
        }, "sim-module");
        tx.setDaemon(true);
        tx.start();
        Thread rx = new Thread(() -> {
            byte[] b = new byte[512];
            while (true) {
                try {
                    DatagramPacket p = new DatagramPacket(b, b.length);
                    sock.receive(p);
                    String c = new String(b, 0, p.getLength(), StandardCharsets.US_ASCII).trim();
                    if (!moduleOn) continue;   // unplugged: no answer
                    say("Modul OBD dostal: " + c);
                    if (c.equals("DTC READ")) dtcRead(sock, mmi);
                    else if (c.equals("DTC CLEAR")) dtcClear(sock, mmi);
                    else if (c.startsWith("PERF ARM")) perfRun(sock, mmi);
                } catch (IOException e) {
                    sleep(500);
                }
            }
        }, "sim-module-rx");
        rx.setDaemon(true);
        rx.start();
    }

    static void send(DatagramSocket s, InetSocketAddress a, String text) {
        try {
            byte[] b = text.getBytes(StandardCharsets.US_ASCII);
            s.send(new DatagramPacket(b, b.length, a));
        } catch (IOException e) {
            // MIBDash not listening yet
        }
    }

    static void dtcRead(DatagramSocket s, InetSocketAddress a) {
        send(s, a, "DTC1 busy=read");
        sleep(500);
        send(s, a, "DTC1 m=0 st=ok f=-1 n=2 d=006F4A:28,0025AE:09 o3=20E9");
        sleep(300);
        send(s, a, "DTC1 m=1 st=ok f=-1 n=0");
        sleep(300);
        send(s, a, "DTC1 m=2 st=ok f=-1 n=1 d=008E00:28");
        sleep(300);
        send(s, a, "DTC1 m=3 st=ok f=0 n=0");
        send(s, a, "DTC1 m=4 st=ok f=-1 n=0");
        send(s, a, "DTC1 done=read");
    }

    static void dtcClear(DatagramSocket s, InetSocketAddress a) {
        send(s, a, "DTC1 busy=clear");
        sleep(800);
        for (int m = 0; m < 5; m++) send(s, a, "DTC1 c=" + m + " st=ok");
        send(s, a, "DTC1 done=clear");
    }

    static void perfRun(DatagramSocket s, InetSocketAddress a) {
        new Thread(() -> {
            send(s, a, "PERF1 id=7 st=ready v=0 t=0 d=0");
            sleep(2000);
            int t100 = 0, t60 = 0, t200 = 0, v200 = 0;
            double v = 0, d = 0;
            for (int t = 0; t <= 14000; t += 200) {
                v = 250 * (1 - Math.exp(-t / 22000.0));
                d += v / 3.6 * 0.2;
                if (t60 == 0 && v >= 60) t60 = t;
                if (t100 == 0 && v >= 100) t100 = t;
                if (t200 == 0 && d >= 200) { t200 = t; v200 = (int) v; }
                send(s, a, "PERF1 id=7 st=run v=" + (int) v + " t=" + t + " d=" + (int) (d * 10)
                        + " t100=" + t100 + " t60=0 t200=" + t200);
                sleep(200);
            }
            send(s, a, "PERF1 id=7 st=done v=" + (int) v + " t=14000 d=" + (int) (d * 10)
                    + " t100=" + t100 + " t60=" + (t100 - t60 + 2100) + " t200=" + t200 + " v200=" + v200);
        }, "sim-perf").start();
    }

    // ------------------------------------------------------------------- UI

    static JSlider sRpm, sSpd, sOil, sCool, sGbx, sBst, sVolt, sSoot, sFill, sEgt;

    static void buildUi() {
        JFrame f = new JFrame("MIBDash - symulator licznika");
        f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        view = new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                int w = W * SCALE_PCT / 100, h = H * SCALE_PCT / 100;
                if (menuShown) {
                    synchronized (img) {
                        ((Graphics2D) g).setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                        g.drawImage(img, 0, 0, w, h, null);
                    }
                } else {
                    g.setColor(new Color(20, 28, 36));
                    g.fillRect(0, 0, w, h);
                    g.setColor(new Color(120, 140, 160));
                    g.drawString("NAV: mapa. Przytrzymaj Spacje, zeby otworzyc menu MIBDash.", 30, h / 2);
                }
            }
        };
        view.setPreferredSize(new Dimension(W * SCALE_PCT / 100, H * SCALE_PCT / 100));
        // the keyboard needs a focus owner: the cluster view takes it (and again on a click)
        view.setFocusable(true);
        view.addMouseListener(new java.awt.event.MouseAdapter() {
            public void mousePressed(java.awt.event.MouseEvent e) { view.requestFocusInWindow(); }
        });
        view.setBackground(Color.BLACK);

        JPanel ctl = new JPanel(new GridLayout(0, 4, 8, 2));
        ctl.setBorder(BorderFactory.createTitledBorder("Modul MIBDash OBD (udawany)"));
        sRpm = slider(ctl, "Obroty /min", 0, 5000, rpm, v -> rpm = v);
        sSpd = slider(ctl, "Predkosc km/h", 0, 250, spd, v -> spd = v);
        sOil = slider(ctl, "Olej silnika C", 20, 140, oil, v -> oil = v);
        sCool = slider(ctl, "Plyn C", 20, 120, cool, v -> cool = v);
        sGbx = slider(ctl, "Olej skrzyni C", 20, 130, gbx, v -> gbx = v);
        sBst = slider(ctl, "Doladowanie x0.1 bar", -2, 25, bst, v -> bst = v);
        sVolt = slider(ctl, "Napiecie x0.01 V", 1100, 1500, volt, v -> volt = v);
        sSoot = slider(ctl, "Sadza x0.1 g", 0, 400, soot, v -> soot = v);
        sFill = slider(ctl, "Zapelnienie DPF %", 0, 100, fill, v -> fill = v);
        sEgt = slider(ctl, "Spaliny przed DPF C", 100, 700, egt1, v -> egt1 = v);

        JComboBox<String> reg = new JComboBox<>(new String[] {"brak wypalania", "wypalanie zadane", "wypalanie AKTYWNE", "wypalanie pasywne"});
        reg.addActionListener(e -> regen = reg.getSelectedIndex());
        JCheckBox on = new JCheckBox("Modul podlaczony", true);
        on.addActionListener(e -> moduleOn = on.isSelected());
        JCheckBox drive = new JCheckBox("Jazda automatyczna");
        drive.addActionListener(e -> autoDrive = drive.isSelected());
        JComboBox<String> car = new JComboBox<>(new String[] {"diesel, automat", "diesel, manual", "benzyna, automat", "benzyna, manual"});
        car.addActionListener(e -> writeCar(car.getSelectedIndex()));
        JPanel opt = new JPanel(new FlowLayout(FlowLayout.LEFT));
        opt.add(new JLabel("DPF:"));
        opt.add(reg);
        opt.add(new JLabel("Auto:"));
        opt.add(car);
        opt.add(on);
        opt.add(drive);
        for (Component c : new Component[] {reg, on, drive, car}) c.setFocusable(false);

        status = new JLabel(" ");
        JLabel help = new JLabel("Klawisze: Gora/Dol = rolka,  Enter = klikniecie,  Spacja (przytrzymaj) = przytrzymanie,  Backspace = przycisk listy (wstecz)");

        JPanel south = new JPanel(new BorderLayout());
        south.add(opt, BorderLayout.NORTH);
        south.add(ctl, BorderLayout.CENTER);
        JPanel bottom = new JPanel(new GridLayout(0, 1));
        bottom.add(help);
        bottom.add(status);
        south.add(bottom, BorderLayout.SOUTH);

        f.getContentPane().add(view, BorderLayout.CENTER);
        f.getContentPane().add(south, BorderLayout.SOUTH);
        KeyboardFocusManager.getCurrentKeyboardFocusManager().addKeyEventDispatcher(Sim::key);
        f.pack();
        f.setLocationRelativeTo(null);
        f.setVisible(true);
        view.requestFocusInWindow();
        f.addWindowFocusListener(new java.awt.event.WindowAdapter() {
            public void windowGainedFocus(java.awt.event.WindowEvent e) { view.requestFocusInWindow(); }
        });
    }

    interface IntSink { void set(int v); }

    static JSlider slider(JPanel p, String name, int min, int max, int val, IntSink sink) {
        JLabel l = new JLabel(name + ": " + val);
        JSlider s = new JSlider(min, max, val);
        s.setFocusable(false);
        s.addChangeListener(e -> { sink.set(s.getValue()); l.setText(name + ": " + s.getValue()); });
        p.add(l);
        p.add(s);
        return s;
    }

    static void syncSliders() {
        sRpm.setValue(rpm);
        sSpd.setValue(spd);
        sBst.setValue(bst);
    }

    static void writeCar(int i) {
        String t = "gearbox=" + ((i & 1) != 0 ? "manual" : "auto") + "\nfuel=" + (i >= 2 ? "petrol" : "diesel") + "\n";
        try (FileOutputStream o = new FileOutputStream(Car.FILE)) {
            o.write(t.getBytes(StandardCharsets.US_ASCII));
            say("Ustawienia auta: " + t.replace('\n', ' ') + "(MIBDash czyta je co 5 s)");
        } catch (IOException e) {
            say("Nie zapisano car.txt: " + e);
        }
    }

    static void say(String s) {
        System.out.println(s);
        SwingUtilities.invokeLater(() -> { if (status != null) status.setText(s); });
    }

    static void sleep(long ms) {
        try { Thread.sleep(ms); } catch (InterruptedException e) { /* ignore */ }
    }
}
