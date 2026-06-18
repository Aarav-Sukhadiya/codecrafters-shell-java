import java.util.Scanner;
import java.util.Arrays;


public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
      Scanner sc = new Scanner(System.in);

        while (true) {
            String[] builtins = {"exit", "echo", "type"};

            System.out.print("$ ");
            String command = sc.nextLine();

            if (command.equals("exit")) {
                break;
            }
            else if (command.startsWith("echo ")) {
                System.out.println(command.substring(5));
            }
            else if (command.startsWith("type ")) {
                String cmd = command.substring(5);

                if (Arrays.asList(builtins).contains(cmd)) {
                    System.out.println(cmd + " is a shell builtin");
                } 
                else {
                    System.out.println(cmd + ": not found");
                }
            }
            else {
                System.out.println(command + ": command not found");
            }
        }    
    }
}

