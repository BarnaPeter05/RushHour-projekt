package model;

/** A target car's exit direction and its row (horizontal) or column (vertical). */
public record TargetExit(Direction direction, int coordinate) {

    public TargetExit {
        if (direction == null || coordinate < 0) {
            throw new IllegalArgumentException("A kijárat iránya és koordinátája érvényes kell legyen.");
        }
    }

    public boolean isHorizontal() {
        return direction.isHorizontal();
    }
}
