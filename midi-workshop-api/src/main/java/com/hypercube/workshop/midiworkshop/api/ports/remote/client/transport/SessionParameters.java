package com.hypercube.workshop.midiworkshop.api.ports.remote.client.transport;

/**
 * Parameters of one synthesizer session opened on a transport endpoint.
 *
 * @param networkId  CRC32 of the device name
 * @param password   password sent with OPEN_SESSION
 * @param definition full remote device definition ({@code host:port:deviceName})
 */
public record SessionParameters(long networkId, String password, String definition) {
}
