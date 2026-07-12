package me.guivnf.mods.windowedguis.server;

public final class BroadcastGuard
{

    public static volatile boolean inTrackedBroadcastLoop;

    public static volatile boolean closeRequestedDuringBroadcast;

    private BroadcastGuard() {}
}
