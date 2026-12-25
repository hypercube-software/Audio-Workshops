package com.hypercube.mpm.sonobus.tunnel.protocol;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * OSC message {@code /aoo/client/peer/join} sent by the AOO server to a client when another
 * member joins the group.
 */
@Getter
@Setter
@AllArgsConstructor
@EqualsAndHashCode
public class PeerJoinMessage {
    private String group;
    private String user;
    private String publicHost;
    private int publicPort;
    private String localHost;
    private int localPort;
    /** Random anti-symmetric-NAT token, optional in the protocol. */
    private Long token;
}
