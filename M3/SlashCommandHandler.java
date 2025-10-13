package M3;

import java.util.*;

/*
Challenge 2: Simple Slash Command Handler
-----------------------------------------
- Accept user input as slash commands
  - "/greet <name>" → Prints "Hello, <name>!"
  - "/roll <num>d<sides>" → Roll <num> dice with <sides> and returns a single outcome as "Rolled <num>d<sides> and got <result>!"
  - "/echo <message>" → Prints the message back
  - "/quit" → Exits the program
- Commands are case-insensitive
- Print an error for unrecognized commands
- Print errors for invalid command formats (when applicable)
- Capture 3 variations of each command except "/quit"
*/

import java.util.Scanner;

public class SlashCommandHandler extends BaseClass {
    private static String ucid = "pa478"; // <-- change to your UCID

    
    public static void main(String[] args) {
        printHeader(ucid, 2, "Objective: Implement a simple slash command parser.");

        Scanner scanner = new Scanner(System.in);

        // Can define any variables needed here

        Random random = new Random();

        while (true) {
            //pa478 forgot to write the time but 10/13/2025, est. 5:00PM
            System.out.print("Enter command: ");
            // get entered text
            String userInput = scanner.nextLine();
            
            String command = "";
            if (userInput.contains(" ")) {
                command = userInput.substring(0,userInput.indexOf(" "));
            }
            else command = userInput;
            
            
            switch (command) {
                // check if greet
                case "/greet":
                if (userInput.contains(" ")) {
                    int spaceIndex = userInput.indexOf(" ");
                    String arg = userInput.substring(spaceIndex + 1);
                    System.out.println("Hello, " + arg + "!");
                }
                else {
                    System.out.println("Usage: /greet <name>");
                }
               
                break;

                //  // check if roll
                case "/roll":
                    //assuming format is correct, eg. 1d20 - 1 dice, 20 sides.
                    
                    int spaceIndex2 = userInput.indexOf(" ");
                    String arg2 = userInput.substring(spaceIndex2 + 1);

                    //if there is no d or nothing typed out 
                    if (!arg2.contains("d") || !userInput.contains(" ")) {
                        System.out.println("Usage: /roll <numOfDice>d<numOfSides>");
                        return;
                    }
                    String numberOfDice = arg2.substring(0,arg2.indexOf('d'));
                    String numberOfSides = arg2.substring(arg2.indexOf('d') + 1);
                    //try parsing it in case of floats/doubles.
                    try {
                        int numDice = Integer.parseInt(numberOfDice);
                        int numSides = Integer.parseInt(numberOfSides);

                        //checking for negative numbers. 
                        if (numDice <=0 || numSides <= 0) {
                            System.out.println("You entered in a negative number! Redo it.");
                        }
                        else {
                            int result = 0;
                            for (int i = 0; i < numDice; i++) { // rolling and adding up the total.
                                result += random.nextInt(numSides) + 1;
                            }
                            System.out.println("Rolled " +numDice+ "d" +numSides+ " and got " +result+ "!");
                        }
                       
                        


                    } catch (NumberFormatException e) {
                        System.out.println("Please put whole numbers. No negatives, and not zero.");
                    }
                    
                break;

                // // check if echo
                case "/echo":
                    //possibly someone does not type out anything afterward.
                   
                        if (userInput.contains(" ")) {
                            int spaceIndex3 = userInput.indexOf(" ");
                            String arg3 = userInput.substring(spaceIndex3 + 1);
                            System.out.println(arg3);
                            return;
                        }
                        else {
                            System.out.println("Usage /echo <message>");
                            return;
                        }
                        
                
                   

                // // check if quit
                case "/quit":
                    System.out.println("See ya later!");
                break;
                
                

                default: 
                System.out.println("What? The commands are /greet, /roll, /echo, and /quit");
                break;
            }
            

            
            
            

            
           

           
         

           
           break;
        }

        printFooter(ucid, 2);
        scanner.close();
    }

    // private static void greet() {
    //     //// process greet
        
    // }
    // private static void roll() {
    //     //// process roll
    //     //// handle invalid formats
    // }
    // private static void echo() {
    //      //// process echo
    // }
    // private static void quit() {
    //     //// process quit
    //     System.out.println("See ya later!");
    //     return;
    // }
}
