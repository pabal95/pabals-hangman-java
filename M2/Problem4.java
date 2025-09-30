package M2;

public class Problem4 extends BaseClass {
    private static String[] array1 = { "hello world!", "java programming", "special@#$%^&characters", "numbers 123 456",
            "mIxEd CaSe InPut!" };
    private static String[] array2 = { "hello world", "java programming", "this is a title case test",
            "capitalize every word", "mixEd CASE input" };
    private static String[] array3 = { "  hello   world  ", "java    programming  ",
            "  extra    spaces  between   words   ",
            "      leading and trailing spaces      ", "multiple      spaces" };
    private static String[] array4 = { "hello world", "java programming", "short", "a", "even" };

    private static void transformText(String[] arr, int arrayNumber) {
        // Only make edits between the designated "Start" and "End" comments
        printArrayInfoBasic(arr, arrayNumber);

        // Challenge 1: Remove non-alphanumeric characters except spaces
        // Challenge 2: Convert text to Title Case
        // Challenge 3: Trim leading/trailing spaces and remove duplicate spaces
        // Result 1-3: Assign final phrase to `placeholderForModifiedPhrase`
        // Challenge 4 (extra credit): Extract up to middle 3 characters when possible (beginning starts at middle of phrase excluding the first and last characters),
        // assign to 'placeholderForMiddleCharacters'
        
        // if not enough characters assign "Not enough characters"
 
        // Step 1: sketch out plan using comments (include ucid and date)
        // Step 2: Add/commit your outline of comments (required for full credit)
        // Step 3: Add code to solve the problem (add/commit as needed)
        String placeholderForModifiedPhrase = "";
        String placeholderForMiddleCharacters = "";
        
        for (int i = 0; i < arr.length; i++) {
            // Start Solution Edits
            
            //pa478, 9/29/2025 6:57PM
            
            //HOW TO GET SPECIAL CHARACTERS OUT!!!!
            String word = arr[i]; // current string from array
            String cleanString = ""; // has to be in the loop to reset with each iteration

            // loop through each letter to remove special characters
            for (int k = 0; k < word.length(); k++) {
                char character = word.charAt(k); // grabbing each character
                if (Character.isLetterOrDigit(character) || character == ' ') {
                    cleanString += character; // each clean character gets added
                }
            }

            // title case and removing leadingSPACES!!!!!!!
            // this is lowkey similar to problem1
            String titleCaseWord = ""; // same deal, reset each iteration
            boolean lastSpace = true; //<-- similar to problem 1, set to true to get the first letter capital and to make sure title cases are accurate.

            // looping through each letter of the cleaned string
            for (int l = 0; l < cleanString.length(); l++) {
                char character = cleanString.charAt(l); // grabbing each character
                // ONLY IF THE CHARACTER IS NOT A SPACE!!!!
                if (character != ' ') {
                    if (lastSpace) {
                        titleCaseWord += Character.toUpperCase(character); // uppercase if there was space before it.
                    } else {
                        titleCaseWord += Character.toLowerCase(character); // lowercase if the last was not a space but a character
                    }
                    lastSpace = false; // after evaluation we can say it wasn't a space because it HAS to be a letter.
                } else { // has to be a space
                    if (!lastSpace) {
                        titleCaseWord += character; // add space if the last character was not a space
                    }
                    lastSpace = true; // don't add the space and set the thing to TRUE for next iteration
                }
            }

            // trim leading/trailing spaces
           placeholderForModifiedPhrase = titleCaseWord.trim();

             
             
             
                  
             
             
             // End Solution Edits
            System.out.println(String.format("Index[%d] \"%s\"",i, placeholderForModifiedPhrase));
        }

       

        
        System.out.println("\n______________________________________");
    }

    public static void main(String[] args) {
        final String ucid = "pa478"; // <-- change to your UCID
        // No edits below this line
        printHeader(ucid, 4);

        transformText(array1, 1);
        transformText(array2, 2);
        transformText(array3, 3);
        transformText(array4, 4);
        printFooter(ucid, 4);
    }

}
