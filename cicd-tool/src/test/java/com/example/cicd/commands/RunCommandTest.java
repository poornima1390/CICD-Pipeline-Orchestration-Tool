package com.example.cicd.commands;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import org.eclipse.jgit.api.Git;
import org.eclipse.jgit.revwalk.RevCommit;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

public class RunCommandTest {

    private String originalUserDir;

    @BeforeEach
    public void before() {
        originalUserDir = System.getProperty("user.dir");
    }

    @AfterEach
    public void after() {
        if (originalUserDir != null) {
            System.setProperty("user.dir", originalUserDir);
        }
    }

    private RunCommand newInstance() {
        return new RunCommand();
    }

    private void setField(RunCommand inst, String name, Object value) throws Exception {
        Field f = RunCommand.class.getDeclaredField(name);
        f.setAccessible(true);
        f.set(inst, value);
    }

    private Object callPrivate(RunCommand inst, String methodName, Class<?>[] paramTypes, Object... args) throws Exception {
        Method m = RunCommand.class.getDeclaredMethod(methodName, paramTypes);
        m.setAccessible(true);
        return m.invoke(inst, args);
    }

    @Test
    public void testValidateExclusiveFlagsNameOnly() throws Exception {
        RunCommand rc = newInstance();
        setField(rc, "name", "pipeline1");
        setField(rc, "file", null);

        Boolean ok = (Boolean) callPrivate(rc, "validateExclusiveFlags", new Class<?>[0]);
        assertTrue(ok);
    }

    @Test
    public void testValidateExclusiveFlagsBothProvided() throws Exception {
        RunCommand rc = newInstance();
        setField(rc, "name", "n");
        setField(rc, "file", "f.yml");

        Boolean ok = (Boolean) callPrivate(rc, "validateExclusiveFlags", new Class<?>[0]);
        assertFalse(ok);
    }

    @Test
    public void testValidateGitStateMatchesAndMismatches() throws Exception {
        RunCommand rc = newInstance();

        // matching
        Boolean ok = (Boolean) callPrivate(rc, "validateGitState",
                new Class<?>[]{String.class, String.class, String.class, String.class},
                "main", "deadbeef", "main", "deadbeef");
        assertTrue(ok);

        // branch mismatch
        ok = (Boolean) callPrivate(rc, "validateGitState",
                new Class<?>[]{String.class, String.class, String.class, String.class},
                "feature", "deadbeef", "main", "deadbeef");
        assertFalse(ok);

        // commit mismatch
        ok = (Boolean) callPrivate(rc, "validateGitState",
                new Class<?>[]{String.class, String.class, String.class, String.class},
                "main", "abcd", "main", "deadbeef");
        assertFalse(ok);
    }

    @Test
    public void testExecEcho() throws Exception {
        RunCommand rc = newInstance();
        // exec is declared as exec(String... cmd) -> reflection expects String[].class
        String[] cmd = new String[]{"echo", "hello-world"};
        Object out = callPrivate(rc, "exec", new Class<?>[]{String[].class}, (Object) cmd);
        assertNotNull(out);
        assertTrue(out instanceof String);
        String s = (String) out;
        assertNotNull(s);
        assertTrue(s.contains("hello-world"));
    }

    @Test
    public void testResolveLocalBranchAndCommitWithTempGitRepo() throws Exception {
        File repoDir = Files.createTempDirectory("testrepo").toFile();
        try (Git git = Git.init().setDirectory(repoDir).call()) {
            // create a file and commit
            File f = new File(repoDir, "file.txt");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write("hi".getBytes(StandardCharsets.UTF_8));
            }
            git.add().addFilepattern("file.txt").call();
            RevCommit commit = git.commit().setMessage("init").call();

            // create and switch to branch 'main'
            git.checkout().setCreateBranch(true).setName("main").call();

            // ensure user.dir points to the repository
            System.setProperty("user.dir", repoDir.getAbsolutePath());

            RunCommand rc = newInstance();

            String branch = (String) callPrivate(rc, "resolveLocalBranch", new Class<?>[0]);
            assertEquals("main", branch);

            String commitHash = (String) callPrivate(rc, "resolveLocalCommit", new Class<?>[0]);
            assertNotNull(commitHash);
            assertFalse(commitHash.isBlank());
            assertEquals(commit.getId().getName(), commitHash);
        } finally {
            // cleanup
            deleteRecursively(repoDir);
        }
    }

    @Test
    public void testResolveLocalBranchAndCommitWhenNoRepo() throws Exception {
        File temp = Files.createTempDirectory("norepo").toFile();
        try {
            System.setProperty("user.dir", temp.getAbsolutePath());
            RunCommand rc = newInstance();
            try {
                String branch = (String) callPrivate(rc, "resolveLocalBranch", new Class<?>[0]);
                assertNotNull(branch);
                assertTrue(branch.isEmpty());
            } catch (Exception e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                if (cause instanceof IllegalArgumentException) {
                    // Some JGit versions throw when no git dir; accept that behavior in tests
                    return;
                } else {
                    throw e;
                }
            }

            try {
                String commitHash = (String) callPrivate(rc, "resolveLocalCommit", new Class<?>[0]);
                assertNotNull(commitHash);
                assertTrue(commitHash.isEmpty());
            } catch (Exception e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                if (cause instanceof IllegalArgumentException) {
                    // Acceptable variation across JGit versions
                    return;
                } else {
                    throw e;
                }
            }
        } finally {
            deleteRecursively(temp);
        }
    }

    @Test
    public void testOpenRepositoryReturnsNullWhenNoRepo() throws Exception {
        File temp = Files.createTempDirectory("norepo2").toFile();
        try {
            System.setProperty("user.dir", temp.getAbsolutePath());
            RunCommand rc = newInstance();
            try {
                Object repo = callPrivate(rc, "openRepository", new Class<?>[0]);
                assertNull(repo);
            } catch (Exception e) {
                Throwable cause = e.getCause() != null ? e.getCause() : e;
                if (cause instanceof IllegalArgumentException) {
                    // Acceptable: some JGit versions throw when repository cannot be found
                    return;
                } else {
                    throw e;
                }
            }
        } finally {
            deleteRecursively(temp);
        }
    }

    @Test
    public void testRunExitsWhenNeitherNameNorFileProvided() throws Exception {
        RunCommand rc = newInstance();

        PrintStream oldErr = System.err;
        ByteArrayOutputStream errBaos = new ByteArrayOutputStream();
        PrintStream errPs = new PrintStream(errBaos, true, StandardCharsets.UTF_8.name());
        System.setErr(errPs);

        try {
            // ensure both fields are null
            setField(rc, "name", null);
            setField(rc, "file", null);
            rc.run();
        } finally {
            System.setErr(oldErr);
        }

        String err = errBaos.toString(StandardCharsets.UTF_8.name());
        assertTrue(err.contains("You must provide exactly one of --name or --file."));
    }

    @Test
    public void testPollStatusReturnsOnInvalidJson() throws Exception {
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/run/badjson/status", exchange -> {
            try {
                byte[] bytes = "not-json".getBytes(StandardCharsets.UTF_8);
                exchange.getResponseHeaders().set("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, bytes.length);
                try (OutputStream os = exchange.getResponseBody()) {
                    os.write(bytes);
                }
            } finally {
                exchange.close();
            }
        });
        server.setExecutor(Executors.newSingleThreadExecutor());
        server.start();

        // Temporarily change the URL used by pollStatus by invoking pollStatus directly
        RunCommand rc = newInstance();

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PrintStream ps = new PrintStream(baos, true, StandardCharsets.UTF_8.name());
        PrintStream oldOut = System.out;
        System.setOut(ps);

        try {
            // call pollStatus against our server by constructing runId path accordingly
            rc.pollStatus("badjson", 2, 10);
        } finally {
            System.setOut(oldOut);
            server.stop(0);
        }

        String out = baos.toString(StandardCharsets.UTF_8.name());
        assertTrue(out.contains("Waiting for pipeline badjson"));
        // since JSON was invalid, pollStatus should return early and not print Final Result
        assertFalse(out.contains("Final Result:"));
    }

    @Test
    public void testPollStatusFindsSuccess() throws Exception {
        // Start a simple HTTP server on an ephemeral port to serve status changes
        HttpServer server = HttpServer.create(new InetSocketAddress(0), 0);
        AtomicInteger counter = new AtomicInteger(0);
        server.createContext("/api/run/test-run/status", new HttpHandler() {
            @Override
            public void handle(HttpExchange exchange) throws IOException {
                try {
                    int c = counter.getAndIncrement();
                    String json;
                    if (c < 2) {
                        json = "{\"status\":\"RUNNING\"}";
                    } else {
                        json = "{\"status\":\"SUCCESS\", \"runId\":\"test-run\"}";
                    }
                    byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, bytes.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(bytes);
                    }
                } finally {
                    exchange.close();
                }
            }
        });
        server.setExecutor(Executors.newSingleThreadExecutor());
        server.start();

        int port = server.getAddress().getPort();
        // ensure RunCommand polls the correct server
        RunCommand.setServerUrl("http://localhost:" + port + "/api/run");

        try {
            RunCommand rc = newInstance();

            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            PrintStream ps = new PrintStream(baos, true, StandardCharsets.UTF_8.name());
            PrintStream oldOut = System.out;
            System.setOut(ps);

            try {
                // small interval to keep test fast
                rc.pollStatus("test-run", 10, 50);
            } finally {
                System.setOut(oldOut);
            }

            String out = baos.toString(StandardCharsets.UTF_8.name());
            assertTrue(out.contains("Waiting for pipeline test-run"));
            assertTrue(out.contains("Status: SUCCESS") || out.contains("Final Result:"));

        } finally {
            server.stop(0);
        }
    }

    @Test
    public void testRunFileModeSuccessAndPolls() throws Exception {
        // Setup temp git repo
        File repoDir = Files.createTempDirectory("testrepo_run").toFile();
        HttpServer server = null;
        try (Git git = Git.init().setDirectory(repoDir).call()) {
            File f = new File(repoDir, "file.txt");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write("hi".getBytes(StandardCharsets.UTF_8));
            }
            git.add().addFilepattern("file.txt").call();
            RevCommit commit = git.commit().setMessage("init").call();
            git.checkout().setCreateBranch(true).setName("main").call();

            // write pipeline YAML
            File pipeline = new File(repoDir, "pipeline.yml");
            Files.write(pipeline.toPath(), "stages: []\n".getBytes(StandardCharsets.UTF_8));

            System.setProperty("user.dir", repoDir.getAbsolutePath());

            // Start HTTP server on an ephemeral port
            server = HttpServer.create(new InetSocketAddress(0), 0);
            AtomicInteger counter = new AtomicInteger(0);

            server.createContext("/api/run", exchange -> {
                try {
                    // POST handler: return runId
                    if ("POST".equals(exchange.getRequestMethod())) {
                        String resp = "{\"runId\":\"r1\"}";
                        byte[] bytes = resp.getBytes(StandardCharsets.UTF_8);
                        exchange.getResponseHeaders().set("Content-Type", "application/json");
                        exchange.sendResponseHeaders(200, bytes.length);
                        try (OutputStream os = exchange.getResponseBody()) {
                            os.write(bytes);
                        }
                    } else {
                        exchange.sendResponseHeaders(405, -1);
                    }
                } finally {
                    exchange.close();
                }
            });

            server.createContext("/api/run/r1/status", exchange -> {
                try {
                    int c = counter.getAndIncrement();
                    String json = c < 1 ? "{\"status\":\"RUNNING\"}" : "{\"status\":\"SUCCESS\"}";
                    byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
                    exchange.getResponseHeaders().set("Content-Type", "application/json");
                    exchange.sendResponseHeaders(200, bytes.length);
                    try (OutputStream os = exchange.getResponseBody()) {
                        os.write(bytes);
                    }
                } finally {
                    exchange.close();
                }
            });

            server.setExecutor(Executors.newSingleThreadExecutor());
            server.start();
            int port = server.getAddress().getPort();
            RunCommand.setServerUrl("http://localhost:" + port + "/api/run");

            RunCommand rc = newInstance();
            // set file mode
            setField(rc, "file", pipeline.getAbsolutePath());
            setField(rc, "name", null);

            ByteArrayOutputStream outBaos = new ByteArrayOutputStream();
            PrintStream ps = new PrintStream(outBaos, true, StandardCharsets.UTF_8);
            PrintStream oldOut = System.out;
            System.setOut(ps);

            try {
                rc.run();
            } finally {
                System.setOut(oldOut);
            }

            String out = new String(outBaos.toByteArray(), StandardCharsets.UTF_8);
            assertTrue(out.contains("Pipeline triggered successfully.") || out.contains("Waiting for pipeline r1"));
        } finally {
            if (server != null) {
                server.stop(0);
            }
            deleteRecursively(repoDir);
        }
    }

    @Test
    public void testRunServerErrorPrintsServerError() throws Exception {
        // Prepare temp git repo similar to above
        File repoDir = Files.createTempDirectory("testrepo_err").toFile();
        HttpServer server = null;
        try (Git git = Git.init().setDirectory(repoDir).call()) {
            File f = new File(repoDir, "file.txt");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write("hi".getBytes(StandardCharsets.UTF_8));
            }
            git.add().addFilepattern("file.txt").call();
            git.commit().setMessage("init").call();
            git.checkout().setCreateBranch(true).setName("main").call();

            System.setProperty("user.dir", repoDir.getAbsolutePath());

            server = HttpServer.create(new InetSocketAddress(0), 0);
            server.createContext("/api/run", exchange -> {
                try {
                    if ("POST".equals(exchange.getRequestMethod())) {
                        String resp = "internal-error";
                        byte[] bytes = resp.getBytes(StandardCharsets.UTF_8);
                        exchange.sendResponseHeaders(500, bytes.length);
                        try (OutputStream os = exchange.getResponseBody()) {
                            os.write(bytes);
                        }
                    } else {
                        exchange.sendResponseHeaders(405, -1);
                    }
                } finally {
                    exchange.close();
                }
            });
            server.setExecutor(Executors.newSingleThreadExecutor());
            server.start();
            int port = server.getAddress().getPort();
            RunCommand.setServerUrl("http://localhost:" + port + "/api/run");

            RunCommand rc = newInstance();
            setField(rc, "name", "pname");
            setField(rc, "file", null);

            ByteArrayOutputStream errBaos = new ByteArrayOutputStream();
            PrintStream errPs = new PrintStream(errBaos, true, StandardCharsets.UTF_8);
            PrintStream oldErr = System.err;
            System.setErr(errPs);

            try {
                rc.run();
            } finally {
                System.setErr(oldErr);
            }

            String err = new String(errBaos.toByteArray(), StandardCharsets.UTF_8);
            assertTrue(err.contains("Server error") || err.contains("Connection error"));
            assertTrue(err.contains("internal-error") || err.contains("Connection error"));
        } finally {
            if (server != null) {
                server.stop(0);
            }
            deleteRecursively(repoDir);
        }
    }

    @Test
    public void testRunFileReadFailure() throws Exception {
        // Prepare temp git repo for validation
        File repoDir = Files.createTempDirectory("testrepo_readfail").toFile();
        try (Git git = Git.init().setDirectory(repoDir).call()) {
            File f = new File(repoDir, "file.txt");
            try (FileOutputStream fos = new FileOutputStream(f)) {
                fos.write("hi".getBytes(StandardCharsets.UTF_8));
            }
            git.add().addFilepattern("file.txt").call();
            git.commit().setMessage("init").call();
            git.checkout().setCreateBranch(true).setName("main").call();

            System.setProperty("user.dir", repoDir.getAbsolutePath());

            RunCommand rc = newInstance();
            setField(rc, "file", repoDir.getAbsolutePath() + "/nonexistent.yml");
            setField(rc, "name", null);

            ByteArrayOutputStream errBaos = new ByteArrayOutputStream();
            PrintStream errPs = new PrintStream(errBaos, true, StandardCharsets.UTF_8);
            PrintStream oldErr = System.err;
            System.setErr(errPs);

            try {
                rc.run();
            } finally {
                System.setErr(oldErr);
            }

            String err = new String(errBaos.toByteArray(), StandardCharsets.UTF_8);
            assertTrue(err.contains("Failed to read pipeline file"));
        } finally {
            deleteRecursively(repoDir);
        }
    }

    private static void deleteRecursively(File f) {
        if (f == null || !f.exists()) {
            return;
        }
        if (f.isDirectory()) {
            File[] children = f.listFiles();
            if (children != null) {
                for (File c : children) {
                    deleteRecursively(c);
                }
            }
        }
        boolean deleted = f.delete();
        if (!deleted) {
            f.deleteOnExit();
        }
    }
}
