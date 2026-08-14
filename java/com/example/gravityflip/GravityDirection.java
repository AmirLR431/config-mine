package com.example.gravityflip;

import org.bukkit.util.Vector;

public enum GravityDirection {
    DOWN(new Vector(0, -1, 0)),
    UP(new Vector(0, 1, 0)),
    NORTH(new Vector(0, 0, -1)),
    SOUTH(new Vector(0, 0, 1)),
    EAST(new Vector(1, 0, 0)),
    WEST(new Vector(-1, 0, 0));

    private final Vector pull;

    GravityDirection(Vector pull) {
        this.pull = pull;
    }

    public Vector getPull() {
        return pull.clone();
    }

    public String display() {
        return switch (this) {
            case DOWN -> "§bDown §7(normal)";
            case UP -> "§dUp §7(inverted)";
            case NORTH -> "§dNorth";
            case SOUTH -> "§dSouth";
            case EAST -> "§dEast";
            case WEST -> "§dWest";
        };
    }
}
