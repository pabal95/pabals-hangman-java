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
        
        for(int i = 0; i <arr.length; i++){
            // Start Solution Edits
            
            //pa478, 9/29/2025 6:57PM
            /*
             * HOW TO GET SPECIAL CHARACTERS OUT!!!!
             * for (int i = 0; i < arr.length; i++) { //loop through each word
             *      String word = arr[i]; //dont feel like typing out arr[i]
             * 
             *      String cleanString = ""; // has to be in the loop to reset with each iteration
             * 
             *      for(int j = 0; i < word.length; i++) {          // looping through each letter
             *          char character = word.charAt(j);            //grabbing each character
             *          if character is a letter or a digit or a space {
             *          cleanString += character; // each clean character gets added
             *          }
             *      }
             *      //title case and removing leadingSPACES!!!!!!!
             *      //this is lowkey similar to problem1
             *      String titleCaseWord = ""; same deal. 
             *      boolean lastSpace = true; <-- similar to problem 1, set to true to get the first letter capital and to make sure title cases are accurate.
             *      for(int k = 0; k < word.length; k++) {          // looping through each letter
             *          char character = word.charAt(k);            //grabbing each character
             *          if character is not a space {
             *              if the last character was space {
             *                  capitalize
             *              }
             *              if the last character was not a space {
             *                  lowercase
             *              }
             *             if current char is a space {
             *                  if the last character was not a space {
             *                     add to titleCaseword
             *                     }
             *                  else last letter was a space = true. 
             *          }
             *          }
             *          
             *          
             *      }
             *      
             * }
             * 
             * 
             * 
             *      
             * 
             */
             // End Solution Edits
            System.out.println(String.format("Index[%d] \"%s\" | Middle: \"%s\"",i, placeholderForModifiedPhrase, placeholderForMiddleCharacters));
        }

       

        
        System.out.println("\n______________________________________");
    }

    public static void main(String[] args) {
        final String ucid = "mt85"; // <-- change to your UCID
        // No edits below this line
        printHeader(ucid, 4);

        transformText(array1, 1);
        transformText(array2, 2);
        transformText(array3, 3);
        transformText(array4, 4);
        printFooter(ucid, 4);
    }

}
