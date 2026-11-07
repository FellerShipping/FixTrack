package Util;

import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/** Hash de contraseñas con salt (PBKDF2), sin librerías externas. */
public class Seguridad {

    private static final int ITERACIONES = 120000;

    /** Devuelve "salt:hash" en Base64; cabe en VARCHAR(255). */
    public static String hash(String clave) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        return Base64.getEncoder().encodeToString(salt) + ":"
                + Base64.getEncoder().encodeToString(derivar(clave, salt));
    }

    /** Compara la clave escrita contra lo guardado en la base. */
    public static boolean verificar(String clave, String guardado) {
        try {
            String[] partes = guardado.split(":");
            byte[] salt = Base64.getDecoder().decode(partes[0]);
            byte[] esperado = Base64.getDecoder().decode(partes[1]);
            return MessageDigest.isEqual(esperado, derivar(clave, salt));
        } catch (Exception e) {
            return false;
        }
    }

    private static byte[] derivar(String clave, byte[] salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(clave.toCharArray(), salt, ITERACIONES, 256);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}