package com.enokdev.boutique.backup;

import java.net.InetSocketAddress;
import java.net.Socket;

/**
 * Teste si une connexion Internet est disponible, pour la copie cloud
 * optionnelle. Injectable afin de rester déterministe en test.
 */
@FunctionalInterface
public interface ConnectivityCheck {

    boolean isOnline();

    /**
     * Implémentation par défaut : brève tentative TCP vers un hôte public
     * (résolveur DNS Cloudflare), sans dépendance externe. Échoue vite et
     * silencieusement hors-ligne.
     */
    static ConnectivityCheck tcpProbe() {
        return () -> {
            try (Socket socket = new Socket()) {
                socket.connect(new InetSocketAddress("1.1.1.1", 53), 1500);
                return true;
            } catch (Exception e) {
                return false;
            }
        };
    }
}
