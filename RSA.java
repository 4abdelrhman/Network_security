
import java.math.BigInteger;
import java.util.Scanner;

public class RSA {

    static Scanner input = new Scanner(System.in);

    static BigInteger p, q, n, phi, e, d;

    public static BigInteger extendedEuclidean(BigInteger phi, BigInteger e) {
        BigInteger r1 = phi;
        BigInteger r2 = e;
        BigInteger t1 = BigInteger.ZERO;
        BigInteger t2 = BigInteger.ONE;

        while (!r2.equals(BigInteger.ZERO)) {
            BigInteger quotient = r1.divide(r2);

            BigInteger r = r1.subtract(quotient.multiply(r2));
            BigInteger t = t1.subtract(quotient.multiply(t2));

            r1 = r2;
            r2 = r;

            t1 = t2;
            t2 = t;
        }

        if (!r1.equals(BigInteger.ONE)) {
            throw new ArithmeticException("Modular inverse does not exist.");
        }

        return t1.mod(phi);
    }

    public static void generateKeys() {

        while (true) {
            System.out.print("Enter prime p: ");
            p = new BigInteger(input.nextLine());

            System.out.print("Enter prime q: ");
            q = new BigInteger(input.nextLine());

            if (p.equals(q) || !p.isProbablePrime(100)
                    || !q.isProbablePrime(100)) {
                System.out.println("Please enter two different prime numbers.\n");
                continue;
            }

            break;
        }

        n = p.multiply(q);
        phi = p.subtract(BigInteger.ONE)
                .multiply(q.subtract(BigInteger.ONE));

        while (true) {
            System.out.print("Enter public exponent e: ");
            e = new BigInteger(input.nextLine());

            if (e.compareTo(BigInteger.ONE) > 0
                    && e.compareTo(phi) < 0
                    && e.gcd(phi).equals(BigInteger.ONE)) {
                break;
            }

            System.out.println("Invalid e. It must satisfy 1 < e < phi and gcd(e, phi) = 1.");
        }

        d = extendedEuclidean(phi, e);

        System.out.println("\nKeys generated successfully!");
        System.out.println("Public Key: (" + e + ", " + n + ")");
        System.out.println("Private Key: (" + d + ", " + n + ")");
    }

    public static void encrypt() {

        System.out.print("Enter plaintext number M: ");
        BigInteger message = new BigInteger(input.nextLine());

        if (message.signum() < 0 || message.compareTo(n) >= 0) {
            System.out.println("M must satisfy 0 <= M < n.");
            return;
        }

        BigInteger ciphertext = message.modPow(e, n);

        System.out.println("Encrypted message: " + ciphertext);
    }

    public static void decrypt() {

        System.out.print("Enter ciphertext C: ");
        BigInteger ciphertext = new BigInteger(input.nextLine());

        if (ciphertext.signum() < 0 || ciphertext.compareTo(n) >= 0) {
            System.out.println("C must satisfy 0 <= C < n.");
            return;
        }

        BigInteger message = ciphertext.modPow(d, n);

        System.out.println("Decrypted message: " + message);
    }

    public static void main(String[] args) {

        System.out.println("===== RSA Algorithm =====");

        generateKeys();

        while (true) {

            System.out.println("\n===== MENU =====");
            System.out.println("1. Encryption");
            System.out.println("2. Decryption");
            System.out.println("3. Exit");
            System.out.print("Choose an option: ");

            String choice = input.nextLine();

            switch (choice) {

                case "1":
                    encrypt();
                    break;

                case "2":
                    decrypt();
                    break;

                case "3":
                    System.out.println("Program terminated.");
                    return;

                default:
                    System.out.println("Invalid choice. Try again.");
            }
        }
    }
}
