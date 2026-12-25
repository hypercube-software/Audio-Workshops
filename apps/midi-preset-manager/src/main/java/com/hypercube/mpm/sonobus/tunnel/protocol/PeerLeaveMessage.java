package com.hypercube.mpm.sonobus.tunnel.protocol;

import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.Getter;
import lombok.Setter;

/**
 * OSC message {@code /aoo/client/peer/leave} sent by the AOO server when a member leaves a group.
 */
@Getter
@Setter
@AllArgsConstructor
@EqualsAndHashCode
public class PeerLeaveMessage {
    private String group;
    private String user;
}
