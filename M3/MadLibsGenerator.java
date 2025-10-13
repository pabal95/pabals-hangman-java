package M3;
import java.util.*; //just to make my life easier.
import java.io.File;
import java.io.FileNotFoundException;
import java.util.ArrayList;
import java.util.List;
import java.util.Scanner;
//importing random
import java.util.Random;

/*
Challenge 3: Mad Libs Generator (Randomized Stories)
-----------------------------------------------------
- Load a **random** story from the "stories" folder
- Extract **each line** into a collection (i.e., ArrayList)
- Prompts user for each placeholder (i.e., <adjective>) 
    - Any word the user types is acceptable, no need to verify if it matches the placeholder type
    - Any placeholder with underscores should display with spaces instead
- Replace placeholders with user input (assign back to original slot in collection)
*/

public class MadLibsGenerator extends BaseClass {
    private static final String STORIES_FOLDER = "M3/stories";
    private static String ucid = "pa478"; // <-- change to your ucid

    public static void main(String[] args) {
        printHeader(ucid, 3,
                "Objective: Implement a Mad Libs generator that replaces placeholders dynamically.");

        Scanner scanner = new Scanner(System.in);
        File folder = new File(STORIES_FOLDER);

        if (!folder.exists() || !folder.isDirectory() || folder.listFiles().length == 0) {
            System.out.println("Error: No stories found in the 'stories' folder.");
            printFooter(ucid, 3);
            scanner.close();
            return;
        }
        List<String> lines = new ArrayList<>();
        // Start edits
        //pa478 @ 10/13/25 3:05PM, i realized this was problem 3 after commit time 4:14PM

        // okay we know there are five stories to get from. I took the liberty to search up methods to get this in an array, listFiles() seems to be good.

        File[] txtFiles = folder.listFiles();
        
        // load a random story file
        Random random = new Random();
        int randomNum = random.nextInt(5); // will go from 0-4.

        // parse the story lines
        try (Scanner fileScanner = new Scanner(txtFiles[randomNum])) { //try-with-resources with scanner
            while (fileScanner.hasNextLine()) { //while it's on the line
                lines.add(fileScanner.nextLine());
            }
        } catch (FileNotFoundException e) { // not that this would be the case but i need to be careful.
            System.out.println("Couldnt find the file you're referencing, check what you're scanning.");
        }
        catch (Exception e) {
            System.out.println("idk man.");
        }

        // iterate through the lines, im not gonna lie, because i havent really worked with arraylists,
        // i had to search up the methods, like I didn't know size() was the length() method for arraylists,
        // nor get() for simple call for index.
        for (int i = 0; i < lines.size(); i++) {
            //get the line.
            String line = lines.get(i);
            
           
            while (line.contains("<") && line.contains(">")) { //condition for <placeholder>
                
                //i do want to try ensuring that the user knows what to type, so I am going to get the placeholder word
                //via extracting the word away from <>
                int startLetter = line.indexOf('<');
                int endLetter = line.indexOf('>');

                String placeholder = line.substring(startLetter, endLetter + 1); //grabbing placeholder via substring method
                //forgot there were underscores..
               
                //would have put this in an if statement but it proved to be more complicated than this.
                String placeholderPrompt = placeholder.replace("_"," "); //replacing underscore with space

                 // prompt the user for each placeholder (note: there may be more than one
                // placeholder in a line)
                System.out.println("PLACEHOLDER REPLACING: ENTER A " + placeholderPrompt + ": ");
                String placeholderInput = scanner.nextLine();

                //actually replacing the line now, i would have done line.length - 1 but some lines have MULTIPLE placeholders.
                line = line.substring(0, startLetter) + placeholderInput + line.substring(endLetter + 1); 

                // apply the update to the same collection slot
                lines.set(i,line);


            }
        }

        

        









        // End edits
        System.out.println("\nYour Completed Mad Libs Story:\n");
        StringBuilder finalStory = new StringBuilder();
        for (String line : lines) {
            finalStory.append(line).append("\n");
        }
        System.out.println(finalStory.toString());

        printFooter(ucid, 3);
        scanner.close();
    }
}
