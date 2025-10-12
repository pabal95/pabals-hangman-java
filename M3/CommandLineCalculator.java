package M3;

/*
Challenge 1: Command-Line Calculator
------------------------------------
- Accept two numbers and an operator as command-line arguments
- Supports addition (+) and subtraction (-)
- Allow integer and floating-point numbers
- Ensures correct decimal places in output based on input (e.g., 0.1 + 0.2 → 1 decimal place)
- Display an error for invalid inputs or unsupported operators
- Capture 5 variations of tests
*/

public class CommandLineCalculator extends BaseClass {
    private static String ucid = "pa478"; // <-- change to your ucid

    public static void main(String[] args) {
        printHeader(ucid, 1, "Objective: Implement a calculator using command-line arguments.");

        if (args.length != 3) {
            System.out.println("Usage: java M3.CommandLineCalculator <num1> <operator> <num2>");
            printFooter(ucid, 1);
            return;
        }

        try {
            System.out.println("Calculating result...");
            //pa478 @ 10/11/25 8:39PM

            // extract the equation (format is <num1> <operator> <num2>)
            String numOne = args[0];
            String operator = args[1];
            String numTwo = args[2];
            
            //store the converted values somewhere and hope that the user actually writes the correct format. 
            double num1 = 0;
            double num2 = 0;
            
                if (!operator.equals("+") && !operator.equals("-")) {
                    throw new IllegalArgumentException("Use + or - dude.");
                }
            
            // check the type of each number and choose appropriate parsing
            try {
                num1 = Double.parseDouble(numOne);
                num2 = Double.parseDouble(numTwo);
            } catch (NumberFormatException e) {
                System.out.println("Please put an actual number in.");
                return;
            }

            //storing result
            double result = 0;

            // check if operator is addition or subtraction

            if (operator.equals("+")) {
                result = num1 + num2;
            }
            else if (operator.equals("-")) {
                result = num1 - num2;
            }
            
            
            //checking the decimal length if any is within the two numbers
            int decimalCount1 = 0;
            int decimalCount2 = 0;
            if (numOne.contains(".")) { 
                // we account for the user putting something like .456, which would be four, index would be zero, but we minus one
                // true length is now 3.
                decimalCount1 = numOne.length() - numOne.indexOf(".") - 1;
            }

            if (numTwo.contains(".")) { 
                decimalCount2 = numTwo.length() - numTwo.indexOf(".") - 1;
            }
            //i would have done each comparison such as 1 < 2, or 1 > 2 , or even 1 == 2 but max covers a lot. 
            int finalDecimalCount = Math.max(decimalCount1, decimalCount2);
            //operator check
            

            // generate the equation result 
            String printResult = String.format("%." + finalDecimalCount + "f", result);
            System.out.println(printResult);
            

        } catch (IllegalArgumentException e) {
            System.out.println(e.getMessage());
        }
         catch (Exception e) {
            System.out.println("Invalid input. Please ensure correct format and valid numbers.");
            return;
        }
        

        printFooter(ucid, 1);
    }
}
