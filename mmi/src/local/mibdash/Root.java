package local.mibdash;

/*
 * File paths. On the unit they are used as written. The PC simulator
 * (sim/, never on the unit) runs with -Dmibdash.root=<folder>, and every
 * path is then taken inside that folder, so the same code runs on a laptop.
 *
 * Java 1.2 class library and language only (the unit's J9).
 */
final class Root {
    static final String R = System.getProperty("mibdash.root");

    private Root() {
    }

    static String f(String path) {
        return R == null ? path : R.concat(path);
    }
}
