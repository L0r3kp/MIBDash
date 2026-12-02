package de.audi.atip.hmi.event;
/* PC simulator stand-in: steering wheel roller step (direction 1 = down). */
public class WheelButtonEvent extends KeyEvent {
    private final int dir;
    public WheelButtonEvent(int dir) { super(10403, 20, 4); this.dir = dir; }
    public int getDirection() { return dir; }
    public String toString() { return "roller step dir=" + dir; }
}
