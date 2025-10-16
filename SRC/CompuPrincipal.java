import java.io.IOException;
import java.net.*;

public class CompuPrincipal {
    private String ip;
    private int puerto;
    private String ipVecinoIzq;
    private int puertoVecinoIzq;
    private String ipVecinoDer;
    private int puertoVecinoDer;
    private String secretKey = null; // si es null => no encripta

    public CompuPrincipal(String ip, int puerto, String ipVecinoIzq, int puertoVecinoIzq, String ipVecinoDer, int puertoVecinoDer) {
        this.ip = ip;
        this.puerto = puerto;
        this.ipVecinoIzq = ipVecinoIzq;
        this.puertoVecinoIzq = puertoVecinoIzq;
        this.ipVecinoDer = ipVecinoDer;
        this.puertoVecinoDer = puertoVecinoDer;
    }

    // Setter opcional para activar encriptación con una passphrase
    public void setSecretKey(String secretKey) {
        this.secretKey = secretKey;
    }

    // Formato general: destinoIp:destinoPuerto|traza#payload
    // payload es o bien texto plano o Base64(ciphertext) si secretKey != null
    public void enviarMensaje(String destinoIp, int destinoPuerto, String msg) throws IOException {
        try {
            // Iniciar con traza vacía y payload (cifrado o no)
            String payload;
            if (secretKey != null) {
                try {
                    payload = CryptoUtil.encryptToBase64(msg, secretKey);
                } catch (Exception e) {
                    e.printStackTrace();
                    payload = msg; // fallback a texto plano si falla cifrado
                }
            } else {
                payload = msg;
            }

            String mensajeCompleto = destinoIp + ":" + destinoPuerto + "|" + "" + "#" + payload;

            // Como origen siempre enviamos al vecino derecho si iniciamos
            if (ipVecinoDer != null) {
                reenviarMensaje(mensajeCompleto, ipVecinoDer, puertoVecinoDer);
            } else if (ipVecinoIzq != null) {
                reenviarMensaje(mensajeCompleto, ipVecinoIzq, puertoVecinoIzq);
            }
        } catch (Exception e) {
            throw new IOException(e);
        }
    }

    public void procesarMensaje(String data) throws IOException {
        try {
            // Separar cabecera y contenido
            String[] partes = data.split("\\|", 2);
            String[] destino = partes[0].split(":");
            String destinoIp = destino[0];
            int destinoPuerto = Integer.parseInt(destino[1]);

            // Separar traza y payload
            String traza = "";
            String payload = "";
            if (partes.length > 1) {
                String resto = partes[1];
                String[] cols = resto.split("#", 2);
                traza = cols.length > 0 ? cols[0] : "";
                payload = cols.length > 1 ? cols[1] : "";
            }

            // Agregar esta compu a la traza
            String nombreCompu = "Compu" + (this.puerto - 4999);
            if (traza == null || traza.isEmpty()) {
                traza = nombreCompu;
            } else {
                traza = traza + " -> " + nombreCompu;
            }

            // Si el mensaje llegó a destino
            if (destinoIp.equals(this.ip) && destinoPuerto == this.puerto) {
                String mensajeFinal = payload;
                if (secretKey != null && payload != null && !payload.isEmpty()) {
                    try {
                        mensajeFinal = CryptoUtil.decryptFromBase64(payload, secretKey);
                    } catch (Exception e) {
                        mensajeFinal = "[ERROR_DESENCRIPTANDO] " + payload;
                        System.err.println("Error desencriptando payload: " + e.getMessage());
                    }
                }

                // Mostrar recorrido y mensaje recibido
                System.out.println("\n[" + ip + ":" + puerto + "]  MENSAJE RECIBIDO:");
                System.out.println("Recorrido: " + traza);
                System.out.println("Mensaje desencriptado: " + mensajeFinal + "\n");

            } else {
                // No es para esta compu, se reenvía
                System.out.println("\n[" + ip + ":" + puerto + "]  REENVIANDO...");
                System.out.println("Destino final: " + destinoIp + ":" + destinoPuerto);
                System.out.println("Mensaje cifrado (Base64): " + payload);
                System.out.println("Traza actual: " + traza + "\n");

                String nuevoData = partes[0] + "|" + traza + "#" + payload;

                if (destinoPuerto > this.puerto && ipVecinoDer != null) {
                    reenviarMensaje(nuevoData, ipVecinoDer, puertoVecinoDer);
                } else if (ipVecinoIzq != null) {
                    reenviarMensaje(nuevoData, ipVecinoIzq, puertoVecinoIzq);
                }
            }

        } catch (Exception e) {
            throw new IOException(e);
        }
    }




    private void reenviarMensaje(String data, String ipDestino, int puertoDestino) throws IOException {
        DatagramSocket ds = new DatagramSocket();
        InetAddress ipReenvio = InetAddress.getByName(ipDestino);
        DatagramPacket dp = new DatagramPacket(data.getBytes(), data.length(), ipReenvio, puertoDestino);
        ds.send(dp);
        ds.close();
    }

    public int getPuerto() {
        return puerto;
    }

    public String getIp() {
        return ip;
    }
}
