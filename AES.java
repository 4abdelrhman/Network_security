
import java.util.Scanner;
import java.util.Arrays;
import java.util.Base64;
import java.nio.charset.StandardCharsets;
import java.security.SecureRandom;

public class AES {

    private static final String SBOX_HEX =
            "637c777bf26b6fc53001672bfed7ab76" +
                    "ca82c97dfa5947f0add4a2af9ca472c0" +
                    "b7fd9326363ff7cc34a5e5f171d83115" +
                    "04c723c31896059a071280e2eb27b275" +
                    "09832c1a1b6e5aa0523bd6b329e32f84" +
                    "53d100ed20fcb15b6acbbe394a4c58cf" +
                    "d0efaafb434d338545f9027f503c9fa8" +
                    "51a3408f929d38f5bcb6da2110fff3d2" +
                    "cd0c13ec5f974417c4a77e3d645d1973" +
                    "60814fdc222a908846eeb814de5e0bdb" +
                    "e0323a0a4906245cc2d3ac629195e479" +
                    "e7c8376d8dd54ea96c56f4ea657aae08" +
                    "ba78252e1ca6b4c6e8dd741f4bbd8b8a" +
                    "703eb5664803f60e613557b986c11d9e" +
                    "e1f8981169d98e949b1e87e9ce5528df" +
                    "8ca1890dbfe6426841992d0fb054bb16";

    private static final int[] SBOX = hexToArray(SBOX_HEX);
    private static final int[] INV_SBOX = new int[256];

    private static final int[] RCON = {
            0x00, 0x01, 0x02, 0x04, 0x08,
            0x10, 0x20, 0x40, 0x80, 0x1B, 0x36
    };

    static {
        for (int i = 0; i < 256; i++) {
            INV_SBOX[SBOX[i]] = i;
        }
    }

    private static int[] hexToArray(String hex) {
        int[] result = new int[hex.length() / 2];

        for (int i = 0; i < result.length; i++) {
            result[i] = Integer.parseInt(
                    hex.substring(i * 2, i * 2 + 2), 16
            );
        }

        return result;
    }

    private static int[][] keyExpansion(byte[] key) {
        int[][] words = new int[44][4];

        for (int i = 0; i < 4; i++) {
            for (int j = 0; j < 4; j++) {
                words[i][j] = key[i * 4 + j] & 0xFF;
            }
        }

        for (int i = 4; i < 44; i++) {
            int[] temp = Arrays.copyOf(words[i - 1], 4);

            if (i % 4 == 0) {
                temp = new int[]{
                        SBOX[temp[1]],
                        SBOX[temp[2]],
                        SBOX[temp[3]],
                        SBOX[temp[0]]
                };

                temp[0] ^= RCON[i / 4];
            }

            for (int j = 0; j < 4; j++) {
                words[i][j] = words[i - 4][j] ^ temp[j];
            }
        }

        return words;
    }

    private static void addRoundKey(int[][] state, int[][] words, int round) {
        for (int c = 0; c < 4; c++) {
            for (int r = 0; r < 4; r++) {
                state[r][c] ^= words[round * 4 + c][r];
            }
        }
    }

    private static void subBytes(int[][] state) {
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                state[r][c] = SBOX[state[r][c]];
            }
        }
    }

    private static void invSubBytes(int[][] state) {
        for (int r = 0; r < 4; r++) {
            for (int c = 0; c < 4; c++) {
                state[r][c] = INV_SBOX[state[r][c]];
            }
        }
    }

    private static void shiftRows(int[][] state) {
        for (int r = 1; r < 4; r++) {
            int[] temp = new int[4];

            for (int c = 0; c < 4; c++) {
                temp[c] = state[r][(c + r) % 4];
            }

            for (int c = 0; c < 4; c++) {
                state[r][c] = temp[c];
            }
        }
    }

    private static void invShiftRows(int[][] state) {
        for (int r = 1; r < 4; r++) {
            int[] temp = new int[4];

            for (int c = 0; c < 4; c++) {
                temp[c] = state[r][(c - r + 4) % 4];
            }

            for (int c = 0; c < 4; c++) {
                state[r][c] = temp[c];
            }
        }
    }

    private static int multiply(int a, int b) {
        int result = 0;

        for (int i = 0; i < 8; i++) {
            if ((b & 1) != 0) {
                result ^= a;
            }

            boolean highBit = (a & 0x80) != 0;
            a = (a << 1) & 0xFF;

            if (highBit) {
                a ^= 0x1B;
            }

            b >>= 1;
        }

        return result;
    }

    private static void mixColumns(int[][] state) {
        for (int c = 0; c < 4; c++) {
            int a = state[0][c];
            int b = state[1][c];
            int d = state[2][c];
            int e = state[3][c];

            state[0][c] = multiply(a, 2) ^ multiply(b, 3) ^ d ^ e;
            state[1][c] = a ^ multiply(b, 2) ^ multiply(d, 3) ^ e;
            state[2][c] = a ^ b ^ multiply(d, 2) ^ multiply(e, 3);
            state[3][c] = multiply(a, 3) ^ b ^ d ^ multiply(e, 2);
        }
    }

    private static void invMixColumns(int[][] state) {
        for (int c = 0; c < 4; c++) {
            int a = state[0][c];
            int b = state[1][c];
            int d = state[2][c];
            int e = state[3][c];

            state[0][c] = multiply(a, 14) ^ multiply(b, 11)
                    ^ multiply(d, 13) ^ multiply(e, 9);

            state[1][c] = multiply(a, 9) ^ multiply(b, 14)
                    ^ multiply(d, 11) ^ multiply(e, 13);

            state[2][c] = multiply(a, 13) ^ multiply(b, 9)
                    ^ multiply(d, 14) ^ multiply(e, 11);

            state[3][c] = multiply(a, 11) ^ multiply(b, 13)
                    ^ multiply(d, 9) ^ multiply(e, 14);
        }
    }

    private static byte[] encryptBlock(byte[] input, int[][] words) {
        int[][] state = new int[4][4];

        for (int i = 0; i < 16; i++) {
            state[i % 4][i / 4] = input[i] & 0xFF;
        }

        addRoundKey(state, words, 0);

        for (int round = 1; round <= 9; round++) {
            subBytes(state);
            shiftRows(state);
            mixColumns(state);
            addRoundKey(state, words, round);
        }

        subBytes(state);
        shiftRows(state);
        addRoundKey(state, words, 10);

        byte[] output = new byte[16];

        for (int i = 0; i < 16; i++) {
            output[i] = (byte) state[i % 4][i / 4];
        }

        return output;
    }

    private static byte[] decryptBlock(byte[] input, int[][] words) {
        int[][] state = new int[4][4];

        for (int i = 0; i < 16; i++) {
            state[i % 4][i / 4] = input[i] & 0xFF;
        }

        addRoundKey(state, words, 10);

        for (int round = 9; round >= 1; round--) {
            invShiftRows(state);
            invSubBytes(state);
            addRoundKey(state, words, round);
            invMixColumns(state);
        }

        invShiftRows(state);
        invSubBytes(state);
        addRoundKey(state, words, 0);

        byte[] output = new byte[16];

        for (int i = 0; i < 16; i++) {
            output[i] = (byte) state[i % 4][i / 4];
        }

        return output;
    }

    public static String encrypt(String plainText, String key) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);

        if (keyBytes.length != 16) {
            throw new IllegalArgumentException("Key must be exactly 16 bytes.");
        }

        byte[] data = plainText.getBytes(StandardCharsets.UTF_8);

        int padding = 16 - (data.length % 16);
        byte[] padded = Arrays.copyOf(data, data.length + padding);

        Arrays.fill(padded, data.length, padded.length, (byte) padding);

        byte[] iv = new byte[16];
        new SecureRandom().nextBytes(iv);

        int[][] words = keyExpansion(keyBytes);

        byte[] encrypted = new byte[padded.length];
        byte[] previous = iv.clone();

        for (int i = 0; i < padded.length; i += 16) {
            byte[] block = Arrays.copyOfRange(padded, i, i + 16);

            for (int j = 0; j < 16; j++) {
                block[j] ^= previous[j];
            }

            byte[] result = encryptBlock(block, words);

            System.arraycopy(result, 0, encrypted, i, 16);
            previous = result;
        }

        byte[] output = new byte[16 + encrypted.length];

        System.arraycopy(iv, 0, output, 0, 16);
        System.arraycopy(encrypted, 0, output, 16, encrypted.length);

        return Base64.getEncoder().encodeToString(output);
    }

    public static String decrypt(String cipherText, String key) {
        byte[] keyBytes = key.getBytes(StandardCharsets.UTF_8);

        if (keyBytes.length != 16) {
            throw new IllegalArgumentException("Key must be exactly 16 bytes.");
        }

        byte[] decoded = Base64.getDecoder().decode(cipherText);

        if (decoded.length < 32 || decoded.length % 16 != 0) {
            throw new IllegalArgumentException("Invalid encrypted data.");
        }

        byte[] iv = Arrays.copyOfRange(decoded, 0, 16);
        byte[] encrypted = Arrays.copyOfRange(decoded, 16, decoded.length);

        int[][] words = keyExpansion(keyBytes);

        byte[] decrypted = new byte[encrypted.length];
        byte[] previous = iv.clone();

        for (int i = 0; i < encrypted.length; i += 16) {
            byte[] block = Arrays.copyOfRange(encrypted, i, i + 16);
            byte[] result = decryptBlock(block, words);

            for (int j = 0; j < 16; j++) {
                decrypted[i + j] = (byte) (result[j] ^ previous[j]);
            }

            previous = block;
        }

        int padding = decrypted[decrypted.length - 1] & 0xFF;

        if (padding < 1 || padding > 16) {
            throw new IllegalArgumentException("Invalid padding.");
        }

        for (int i = decrypted.length - padding; i < decrypted.length; i++) {
            if ((decrypted[i] & 0xFF) != padding) {
                throw new IllegalArgumentException("Invalid padding.");
            }
        }

        byte[] original = Arrays.copyOf(
                decrypted, decrypted.length - padding
        );

        return new String(original, StandardCharsets.UTF_8);
    }


    public static void main(String[] args) {
        Scanner input = new Scanner(System.in);

        while (true) {
            System.out.println("\n===== AES ENCRYPTION & DECRYPTION =====");
            System.out.println("1. Encrypt");
            System.out.println("2. Decrypt");
            System.out.println("3. Exit");
            System.out.print("Choose an option: ");

            String choice = input.nextLine();

            try {
                switch (choice) {
                    case "1":
                        System.out.print("Enter plain text: ");
                        String plainText = input.nextLine();
                        System.out.print("Enter AES-128 key (16 bytes): ");
                        String encryptKey = input.nextLine();
                        String encrypted = encrypt(plainText, encryptKey);
                        System.out.println("\nEncrypted text: " + encrypted);
                        break;
                    case "2":
                        System.out.print("Enter encrypted text: ");
                        String cipherText = input.nextLine();
                        System.out.print("Enter AES-128 key (16 bytes): ");
                        String decryptKey = input.nextLine();
                        String decrypted = decrypt(cipherText, decryptKey);
                        System.out.println("\nDecrypted text: " + decrypted);
                        break;
                    case "3":
                        System.out.println("Exiting program...");
                        input.close();
                        return;
                    default:
                        System.out.println("Invalid choice. Please try again.");
                }
            } catch (Exception e) {
                System.out.println("Error: " + e.getMessage());
            }
        }
    }
}
