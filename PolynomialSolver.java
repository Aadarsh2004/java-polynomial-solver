import java.math.BigInteger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Solves for the polynomial coefficients but is modified to ONLY output c0.
 *
 * The JSON input string is parsed using Java's built-in regular expressions.
 * The core logic uses a system of linear equations (represented by a Vandermonde
 * matrix) which is then solved with Gaussian elimination. All calculations use a
 * custom `Rational` class with `BigInteger` to ensure perfect precision.
 */
public class PolynomialSolver {

    public static void main(String[] args) {
        // First test case from the prompt
        String testCase1 = "{\n" +
                "    \"keys\": {\n" +
                "        \"n\": 4,\n" +
                "        \"k\": 3\n" +
                "    },\n" +
                "    \"1\": {\n" +
                "        \"base\": \"10\",\n" +
                "        \"value\": \"4\"\n" +
                "    },\n" +
                "    \"2\": {\n" +
                "        \"base\": \"2\",\n" +
                "        \"value\": \"111\"\n" +
                "    },\n" +
                "    \"3\": {\n" +
                "        \"base\": \"10\",\n" +
                "        \"value\": \"12\"\n" +
                "    },\n" +
                "    \"6\": {\n" +
                "        \"base\": \"4\",\n" +
                "        \"value\": \"213\"\n" +
                "    }\n" +
                "}";

        // Second test case from the prompt
        String testCase2 = "{\n" +
                "  \"keys\": {\n" +
                "    \"n\": 10,\n" +
                "    \"k\": 7\n" +
                "  },\n" +
                "  \"1\": {\n" +
                "    \"base\": \"6\",\n" +
                "    \"value\": \"13444211440455345511\"\n" +
                "  },\n" +
                "  \"2\": {\n" +
                "    \"base\": \"15\",\n" +
                "    \"value\": \"aed7015a346d635\"\n" +
                "  },\n" +
                "  \"3\": {\n" +
                "    \"base\": \"15\",\n" +
                "    \"value\": \"6aeeb69631c227c\"\n" +
                "  },\n" +
                "  \"4\": {\n" +
                "    \"base\": \"16\",\n" +
                "    \"value\": \"e1b5e05623d881f\"\n" +
                "  },\n" +
                "  \"5\": {\n" +
                "    \"base\": \"8\",\n" +
                "    \"value\": \"316034514573652620673\"\n" +
                "  },\n" +
                "  \"6\": {\n" +
                "    \"base\": \"3\",\n" +
                "    \"value\": \"2122212201122002221120200210011020220200\"\n" +
                "  },\n" +
                "  \"7\": {\n" +
                "    \"base\": \"3\",\n" +
                "    \"value\": \"20120221122211000100210021102001201112121\"\n" +
                "  },\n" +
                "  \"8\": {\n" +
                "    \"base\": \"6\",\n" +
                "    \"value\": \"20220554335330240002224253\"\n" +
                "  },\n" +
                "  \"9\": {\n" +
                "    \"base\": \"12\",\n" +
                "    \"value\": \"45153788322a1255483\"\n" +
                "  },\n" +
                "  \"10\": {\n" +
                "    \"base\": \"7\",\n" +
                "    \"value\": \"1101613130313526312514143\"\n" +
                "  }\n" +
                "}";

        System.out.println("--- Solving Test Case 1 ---");
        solvePolynomial(testCase1);
        System.out.println("\n--- Solving Test Case 2 ---");
        solvePolynomial(testCase2);
    }

    /**
     * Parses the JSON input using regex, sets up the linear equations, solves, and prints.
     */
    public static void solvePolynomial(String jsonInput) {
        // 1. Parse JSON using regular expressions
        Pattern kPattern = Pattern.compile("\"k\":\\s*(\\d+)");
        Matcher kMatcher = kPattern.matcher(jsonInput);
        if (!kMatcher.find()) {
            System.err.println("Could not find 'k' in the input.");
            return;
        }
        int k = Integer.parseInt(kMatcher.group(1));

        BigInteger[] x = new BigInteger[k];
        BigInteger[] y = new BigInteger[k];

        for (int i = 0; i < k; i++) {
            String pointKey = String.valueOf(i + 1);
            x[i] = new BigInteger(pointKey);

            Pattern pointPattern = Pattern.compile("(?s)\"" + pointKey + "\":\\s*\\{\\s*([^}]+?)\\s*\\}");
            Matcher pointMatcher = pointPattern.matcher(jsonInput);
            if (!pointMatcher.find()) {
                System.err.println("Data for point " + pointKey + " not found.");
                return;
            }
            String pointData = pointMatcher.group(1);

            Pattern basePattern = Pattern.compile("\"base\":\\s*\"(\\d+)\"");
            Matcher baseMatcher = basePattern.matcher(pointData);
            Pattern valuePattern = Pattern.compile("\"value\":\\s*\"([a-zA-Z0-9]+)\"");
            Matcher valueMatcher = valuePattern.matcher(pointData);

            if (baseMatcher.find() && valueMatcher.find()) {
                int base = Integer.parseInt(baseMatcher.group(1));
                String value = valueMatcher.group(1);
                y[i] = new BigInteger(value, base);
            } else {
                 System.err.println("Could not parse base/value for point " + pointKey);
                 return;
            }
        }

        // 2. Set up the augmented matrix
        Rational[][] matrix = new Rational[k][k + 1];
        for (int i = 0; i < k; i++) {
            for (int j = 0; j < k; j++) {
                matrix[i][j] = new Rational(x[i].pow(j));
            }
            matrix[i][k] = new Rational(y[i]);
        }

        // 3. Solve the system
        Rational[] coefficients = solveSystem(matrix);

        // 4. Print ONLY the c0 coefficient
        // The coefficients array stores the solution from c0, c1, ..., cm.
        // Therefore, c0 is the element at index 0.
        System.out.println("c0: " + coefficients[0].numerator);
    }

    /**
     * Solves a system of linear equations using Gaussian elimination.
     */
    public static Rational[] solveSystem(Rational[][] matrix) {
        int n = matrix.length;

        // --- Forward Elimination ---
        for (int p = 0; p < n; p++) {
            int max = p;
            for (int i = p + 1; i < n; i++) {
                if (matrix[i][p].abs().compareTo(matrix[max][p].abs()) > 0) {
                    max = i;
                }
            }
            Rational[] temp = matrix[p];
            matrix[p] = matrix[max];
            matrix[max] = temp;

            if (matrix[p][p].isZero()) {
                 throw new ArithmeticException("Matrix is singular.");
            }

            for (int i = p + 1; i < n; i++) {
                Rational factor = matrix[i][p].divide(matrix[p][p]);
                for (int j = p; j < n + 1; j++) {
                    matrix[i][j] = matrix[i][j].subtract(factor.multiply(matrix[p][j]));
                }
            }
        }

        // --- Back Substitution ---
        Rational[] solution = new Rational[n];
        for (int i = n - 1; i >= 0; i--) {
            Rational sum = new Rational(BigInteger.ZERO);
            for (int j = i + 1; j < n; j++) {
                sum = sum.add(matrix[i][j].multiply(solution[j]));
            }
            solution[i] = (matrix[i][n].subtract(sum)).divide(matrix[i][i]);
        }
        return solution;
    }
}

/**
 * Represents rational numbers (fractions) using BigInteger for exact arithmetic.
 */
class Rational {
    public final BigInteger numerator;
    public final BigInteger denominator;

    public Rational(BigInteger n) {
        this.numerator = n;
        this.denominator = BigInteger.ONE;
    }

    public Rational(BigInteger num, BigInteger den) {
        if (den.equals(BigInteger.ZERO)) {
            throw new IllegalArgumentException("Denominator cannot be zero.");
        }
        BigInteger g = num.gcd(den);
        BigInteger n_simplified = num.divide(g);
        BigInteger d_simplified = den.divide(g);

        if (d_simplified.compareTo(BigInteger.ZERO) < 0) {
            this.numerator = n_simplified.negate();
            this.denominator = d_simplified.negate();
        } else {
            this.numerator = n_simplified;
            this.denominator = d_simplified;
        }
    }

    public Rational add(Rational b) {
        BigInteger num = this.numerator.multiply(b.denominator).add(b.numerator.multiply(this.denominator));
        BigInteger den = this.denominator.multiply(b.denominator);
        return new Rational(num, den);
    }

    public Rational subtract(Rational b) {
        BigInteger num = this.numerator.multiply(b.denominator).subtract(b.numerator.multiply(this.denominator));
        BigInteger den = this.denominator.multiply(b.denominator);
        return new Rational(num, den);
    }

    public Rational multiply(Rational b) {
        return new Rational(this.numerator.multiply(b.numerator), this.denominator.multiply(b.denominator));
    }

    public Rational divide(Rational b) {
        if (b.isZero()) {
            throw new ArithmeticException("Division by zero.");
        }
        return new Rational(this.numerator.multiply(b.denominator), this.denominator.multiply(b.numerator));
    }

    public boolean isZero() {
        return this.numerator.equals(BigInteger.ZERO);
    }
    
    public Rational abs() {
        return new Rational(this.numerator.abs(), this.denominator);
    }
    
    public int compareTo(Rational other) {
        return this.numerator.multiply(other.denominator).compareTo(other.numerator.multiply(this.denominator));
    }

    @Override
    public String toString() {
        if (denominator.equals(BigInteger.ONE)) {
            return numerator.toString();
        }
        return numerator + "/" + denominator;
    }
}
