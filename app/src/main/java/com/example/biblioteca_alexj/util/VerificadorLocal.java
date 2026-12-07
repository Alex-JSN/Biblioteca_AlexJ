package com.example.biblioteca_alexj.util;

import android.util.Base64;

import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class VerificadorLocal
{
    private static final int ITERACIONES = 120_000;
    private static final int BITS = 256;

    public static String crear(String contrasena) throws Exception
    {
        byte[] sal = new byte[16];
        new SecureRandom().nextBytes(sal);
        byte[] huella = derivar(contrasena, sal);

        String texto = Base64.encodeToString(sal, Base64.NO_WRAP) + "$"
                + Base64.encodeToString(huella, Base64.NO_WRAP);
        return AlmacenSeguro.cifrar(texto);
    }

    public static boolean coincide(String guardado, String contrasena)
    {
        try
        {
            String texto = AlmacenSeguro.descifrar(guardado);
            if (texto == null)
            {
                return false;
            }
            String[] partes = texto.split("\\$");
            byte[] sal = Base64.decode(partes[0], Base64.NO_WRAP);
            byte[] esperada = Base64.decode(partes[1], Base64.NO_WRAP);
            return MessageDigest.isEqual(esperada, derivar(contrasena, sal));
        }
        catch (Exception e)
        {
            return false;
        }
    }

    private static byte[] derivar(String contrasena, byte[] sal) throws Exception
    {
        PBEKeySpec especificacion = new PBEKeySpec(contrasena.toCharArray(), sal, ITERACIONES, BITS);
        try
        {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(especificacion).getEncoded();
        }
        finally
        {
            especificacion.clearPassword();
        }
    }
}
