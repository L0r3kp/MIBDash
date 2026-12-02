package de.audi.atip.hmi.event;
/* PC simulator stand-in for the unit's key event. */
public class KeyEvent {
    private final int id, code, src;
    public KeyEvent(int id, int code, int src) { this.id = id; this.code = code; this.src = src; }
    public int getID() { return id; }
    public int getKeyCode() { return code; }
    public int getKeySource() { return src; }
    public String toString() { return "KeyEvent id=" + id + " code=" + code + " source=" + src; }
}
