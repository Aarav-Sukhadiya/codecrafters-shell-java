import java.util.Scanner;

public class Main {
    public static void main(String[] args) throws Exception {
        // TODO: Uncomment the code below to pass the first stage
      Scanner sc = new Scanner(System.in);
      while(true){
            String[] builtins = {"exit","echo","type"};
            System.out.print("$ ");
            String command = sc.nextLine();
            if(command.equals("exit")){
              break;
            }
            else if(command.startsWith("echo ")){
              System.out.println(command.substring(5));
            }
            else if(command.startsWith("type ")){
              if(builtins.includes(command.substring(5)){
              System.out.println(command.substring(5) + " is a shell builtin");
            } else{
              System.out.println(command.substring(5) + ": not found");
            }
            }
            else {   
            System.out.println(command + ": command not found");
        }
      }
    }
}

