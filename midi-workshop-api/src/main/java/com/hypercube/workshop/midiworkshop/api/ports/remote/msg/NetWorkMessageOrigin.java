package com.hypercube.workshop.midiworkshop.api.ports.remote.msg;

public enum NetWorkMessageOrigin {
    UDP, TCP, BOTH, WEBSOCKET;

    public NetWorkMessageOrigin opposite() {
        return switch (this) {
            case UDP -> TCP;
            case TCP -> UDP;
            case BOTH -> BOTH;
            case WEBSOCKET -> WEBSOCKET;
        };
    }
}
