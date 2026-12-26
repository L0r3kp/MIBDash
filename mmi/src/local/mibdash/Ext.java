package local.mibdash;

/*
 * 1.0.2: the one place where the 2.x part (MIBDash on the MMI: tile in the
 * main menu and the full MMI screen) plugs into the cluster program.
 *
 * Versions (author 23.12): 1.x.x = cluster only, 2.x.x = with the MMI part.
 * Both are built from the same code; the 1.x jar simply has no ExtMmi class
 * (nor MainIcon, MmiApp, MmiPages ...), so x stays null and every call below
 * does nothing. Only reflection names the 2.x class, so the 1.x sources build
 * on their own. Java 1.2 (J9): no class literals.
 */
abstract class Ext {
    /** The 2.x part, null in 1.x. */
    static Ext x;

    static void load() {
        try {
            x = (Ext) Class.forName("local.mibdash.ExtMmi").newInstance();
            Menu.log("edition: with the MMI part (2.x)");
        } catch (Throwable t) {
            x = null;
            Menu.log("edition: cluster only (1.x)");
        }
    }

    /* Events other than keys; true: taken. */
    static boolean other(Object event) {
        return x != null && x.otherEvent(event);
    }

    /* A key event (de.audi.atip.hmi.event.KeyEvent); true: taken. */
    static boolean key(Object keyEvent) {
        return x != null && x.keyEvent(keyEvent);
    }

    /* Menu's service loop. */
    static void service(long now) {
        if (x != null) {
            x.serviceMmi(now);
        }
    }

    /* A game runs on the MMI screen. */
    static boolean gameActive() {
        return x != null && x.game();
    }

    /* A performance measurement is open on the MMI screen. */
    static boolean perfActive() {
        return x != null && x.perf();
    }

    /* 10 s after the boot is confirmed: the start jar check. */
    static void bootConfirmed() {
        if (x != null) {
            x.startCheck();
        }
    }

    abstract boolean otherEvent(Object event);

    abstract boolean keyEvent(Object keyEvent);

    abstract void serviceMmi(long now);

    abstract boolean game();

    abstract boolean perf();

    abstract void startCheck();
}
