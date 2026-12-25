package dev.hypergamy;

/** The scene in ticks. The server keeps to it for sounds and the end, the client for everything that is seen. */
public final class Timeline {
    /** Reads; wails with the head thrown back; hides its face in its hands. */
    public static final int WAIL = 8, HIDE = 24;
    /** Reaches for the pistol; has it out; holds it to its temple; cocks it; fires. */
    public static final int REACH = 40, DRAW = 45, RAISED = 60, COCK = 64, SHOT = 74;
    public static final int GIVE_UP = SHOT + 24, DRAGON_GIVES_UP = SHOT + 320;

    private Timeline() {}

    /** An entity event no one else uses (the game's own are positive) carries the age of the scene to the clients. */
    static byte event(int age) { return (byte) (Math.min(age, 254) / 2 - 128); }

    /** @return the age, or -1 if the event is not ours */
    public static int age(byte event) { return event < 0 ? (event + 128) * 2 : -1; }
}
