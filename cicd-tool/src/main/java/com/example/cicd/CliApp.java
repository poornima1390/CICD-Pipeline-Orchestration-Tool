package com.example.cicd;

import picocli.CommandLine;
import picocli.CommandLine.Command;
import com.example.cicd.commands.VerifyCommand;
import com.example.cicd.commands.DryRunCommand;
import com.example.cicd.commands.ReportCommand;
import com.example.cicd.commands.RunCommand;

@Command(
    name = "cicd",
    description = "Custom CI/CD System",
    mixinStandardHelpOptions = true,
    version = "1.0.0",
    subcommands = {
        VerifyCommand.class,
        DryRunCommand.class,
        RunCommand.class,
        ReportCommand.class
        
    }
)
public class CliApp implements Runnable {
    
    @Override
    public void run() {
        
        new CommandLine(this).usage(System.out);
    }
    
    public static void main(String[] args) {
        int exitCode = new CommandLine(new CliApp()).execute(args);
        System.exit(exitCode);
    }
}
