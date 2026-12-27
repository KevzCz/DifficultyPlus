package net.pixeldreamstudios.difficultyplus.internal;

public enum TaskScope {
    STRUCTURE_PLACEMENT,
    CHUNK_TASK;

    private final ThreadLocal<Integer> depth = new ThreadLocal<>();

    public void push() {
        Integer current = depth.get();
        depth.set(current == null ? 1 : current + 1);
    }

    public void pop() {
        Integer current = depth.get();
        if (current == null || current <= 1) {
            depth.remove();
            return;
        }
        depth.set(current - 1);
    }

    public boolean active() {
        return depth.get() != null;
    }
}
