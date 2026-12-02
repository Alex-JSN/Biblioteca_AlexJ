package com.example.biblioteca_alexj.util;

import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.util.Base64;

import java.nio.charset.StandardCharsets;
import java.security.KeyStore;

import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;

// Cifra textos cortos (el token) con una clave guardada dentro del Android Keystore
public class AlmacenSeguro
{
    private static final String PROVEEDOR = "AndroidKeyStore";
    private static final String ALIAS = "biblioteca_clave_token";
    private static final String TRANSFORMACION = "AES/GCM/NoPadding";

    private static SecretKey clave() throws Exception
    {
        KeyStore almacen = KeyStore.getInstance(PROVEEDOR);
        almacen.load(null);

        if (!almacen.containsAlias(ALIAS))
        {
            KeyGenerator generador =
                    KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, PROVEEDOR);
            generador.init(new KeyGenParameterSpec.Builder(
                    ALIAS, KeyProperties.PURPOSE_ENCRYPT | KeyProperties.PURPOSE_DECRYPT)
                    .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                    .setKeySize(256)
                    .build());
            return generador.generateKey();
        }
        return ((KeyStore.SecretKeyEntry) almacen.getEntry(ALIAS, null)).getSecretKey();
    }

    public static String cifrar(String texto) throws Exception
    {
        Cipher cifrador = Cipher.getInstance(TRANSFORMACION);
        cifrador.init(Cipher.ENCRYPT_MODE, clave());
        byte[] iv = cifrador.getIV();
        byte[] cifrado = cifrador.doFinal(texto.getBytes(StandardCharsets.UTF_8));
        return Base64.encodeToString(iv, Base64.NO_WRAP) + ":"
                + Base64.encodeToString(cifrado, Base64.NO_WRAP);
    }

    // Devuelve null si no se puede descifrar (por ejemplo, si el texto fue alterado)
    public static String descifrar(String guardado)
    {
        try
        {
            String[] partes = guardado.split(":");
            byte[] iv = Base64.decode(partes[0], Base64.NO_WRAP);
            byte[] cifrado = Base64.decode(partes[1], Base64.NO_WRAP);
            Cipher cifrador = Cipher.getInstance(TRANSFORMACION);
            cifrador.init(Cipher.DECRYPT_MODE, clave(), new GCMParameterSpec(128, iv));
            return new String(cifrador.doFinal(cifrado), StandardCharsets.UTF_8);
        }
        catch (Exception e)
        {
            return null;
        }
    }
}