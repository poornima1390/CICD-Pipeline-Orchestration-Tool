package com.example.cicd;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import picocli.CommandLine;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

public class CliAppTest {

    private PrintStream originalOut;

    @BeforeEach
    public void before() {
        originalOut = System.out;
    }

    @AfterEach
    public void after() {
        System.setOut(originalOut);
    }

    @Test
    public void runPrintsUsageAndContainsSubcommands() {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(baos, true, StandardCharsets.UTF_8);
        System.setOut(ps);

        CliApp app = new CliApp();
        app.run();

        String out = new String(baos.toByteArray(), StandardCharsets.UTF_8);
        assertNotNull(out);
        // usage should list subcommands such as 'verify' and 'dryrun'
        assertTrue(out.contains("verify") || out.contains("dryrun") || out.contains("run") || out.contains("report"));
    }

    @Test
    public void commandLineRegistersExpectedSubcommands() {
        CommandLine cmd = new CommandLine(new CliApp());

        // picocli registers subcommands by their command names
        assertTrue(cmd.getSubcommands().containsKey("verify"));
        assertTrue(cmd.getSubcommands().containsKey("dryrun"));
        assertTrue(cmd.getSubcommands().containsKey("run"));
        assertTrue(cmd.getSubcommands().containsKey("report"));
    }

    @Test
    void shouldShowHelpWhenNoArgumentsProvided() {
        // Given
        CliApp app = new CliApp();
        CommandLine cmd = new CommandLine(app);

        // When
        String helpText = cmd.getUsageMessage();

        // Then
        assertNotNull(helpText);
        assertTrue(helpText.contains("Usage:"));
        assertTrue(helpText.contains("cicd"));
    }

    @Test
    void shouldHaveVerifySubcommand() {
        // Given
        CliApp app = new CliApp();
        CommandLine cmd = new CommandLine(app);

        // When
        CommandLine subcommands = cmd.getSubcommands().get("verify");

        // Then
        assertNotNull(subcommands, "Verify subcommand should be registered");
    }

    @Test
    void shouldReturnZeroExitCodeForHelp() {
        // Given
        CliApp app = new CliApp();
        CommandLine cmd = new CommandLine(app);

        // When
        int exitCode = cmd.execute("--help");

        // Then
        assertEquals(0, exitCode);
    }

    @Test
    void shouldHandleUnknownCommand() {
        // Given
        CliApp app = new CliApp();
        CommandLine cmd = new CommandLine(app);

        // When
        int exitCode = cmd.execute("unknown-command");

        // Then
        assertNotEquals(0, exitCode, "Unknown command should return non-zero exit code");
    }

    // Avoid testing System.exit(...) directly (SecurityManager is deprecated).
}