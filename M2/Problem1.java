package M2;

public class Problem1 extends BaseClass {

    //instance data
    private static int[] array1 = {0,1,2,3,4,5,6,7,8,9};   
    private static int[] array2 = {9,8,7,6,5,4,3,2,1,0};
    private static int[] array3 = {0,0,1,1,2,2,3,3,4,4,5,5,6,6,7,7,8,8,9,9};
    private static int[] array4 = {9,9,8,8,7,7,6,6,5,5,4,4,3,3,2,2,1,1,0,0}; 

    //method
    private static void printOdds(int[] arr, int arrayNumber){

        // Only make edits between the designated "Start" and "End" comments
        printArrayInfo(arr, arrayNumber);

        // Challenge: Print odd values only in a single line separated by commas

        // Step 1: sketch out plan using comments (include ucid and date)
        // Step 2: Add/commit your outline of comments (required for full credit)
        // Step 3: Add code to solve the problem (add/commit as needed)
        System.out.print("Output Array: ");
        // Start Solution Edits
        
        //WHO ARE YOU? pa478, 9/29/2025 @3:40PM

        //have a for each loop sifting through the array and grab odd number via if statement modulus (if there is a remainder).
        // also have the numbers PRINT instead of PRINTLN

        //PREVIOUS CODE
        //  for(int i  = 0; i < arr.length; i++ ) {
        //       if (i == (arr.length - 1 ) & arr[i] != 0) {   // this whole block is just for not putting a comma afterward. 
        //            System.out.print(arr[i]);
        //        }
        //       else if (arr[i] % 2 != 0 & arr[i] != 0) {   // this is for checking whether its an odd number. 
            
        //            System.out.print(arr[i] + ", "); 
        //        }
        //   }

        //redid this whole thing because i noticed
        //it was still printing commas after printing arr[i] in the last valid conditional iteration
        boolean comma = false; //have a comma set to false for the first part so that the number prints, THEN the commas print afterward. 
           for(int i  = 0; i < arr.length; i++ ) {
              if (arr[i] % 2 != 0 & arr[i] != 0) {   // this whole block is just for not putting a comma afterward. 
                   if (comma) {
                    System.out.print(", ");
                   }
                   System.out.print(arr[i]);
                   comma = true;
               }
              
          }
         

        // End Solution Edits
        System.out.println("");
        System.out.println("______________________________________");
    }
    public static void main(String[] args) {
        final String ucid = "pa478"; // <-- change to your UCID
        // no edits below this line
        printHeader(ucid, 1);
        printOdds(array1,1);
        printOdds(array2,2);
        printOdds(array3,3);
        printOdds(array4,4);
        printFooter(ucid, 1);
        
    }
}
