package io.github.west3436.ss13.compat.jade;

/** The leads the framework draws. */
public enum Leads implements Lead {
    /** The device as a whole, or the room it reads: a gauge. */
    BODY(false),
    /** The port things come in at. */
    IN(false),
    /** The port things go out at. */
    OUT(false),
    /** The port on the device's side. */
    SIDE(false),
    /** An item the device holds, which the row's id names: the item itself, small. */
    ITEM(true);

    private final boolean named;

    Leads(boolean named) {
        this.named = named;
    }

    @Override
    public boolean named() {
        return named;
    }
}
