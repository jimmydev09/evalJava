package com.app.evaljava.runner;

import com.app.evaljava.dto.ExecutionResultDTO;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.*;
import java.nio.file.*;

@Service
@ConditionalOnProperty(name = "runner.mode", havingValue = "docker", matchIfMissing = true)
public class DockerCodeRunner implements CodeRunner {

    @Value("${runner.image:openjdk:17-jdk-alpine}")
    private String image;

    @Value("${runner.timeout.compile:5}")
    private int compileTimeoutSec;

    @Value("${runner.timeout.run:3}")
    private int runTimeoutSec;

    @Value("${runner.cpu:1}")
    private String cpus;

    @Value("${runner.memory:256m}")
    private String memory;

    @Value("${runner.pidsLimit:128}")
    private String pidsLimit;

    @Override
    public ExecutionResultDTO run(String code) throws Exception {
        Path jobDir = Files.createTempDirectory("job-");
        Path src = jobDir.resolve("Main.java");
        Files.writeString(src, code);

        String[] cmd = new String[]{
                "docker","run","--rm",
                "--cpus="+cpus,
                "--memory="+memory,
                "--pids-limit="+pidsLimit,
                "--network","none",
                "--read-only",
                "--tmpfs","/tmp:rw,size=64m",
                "-v", jobDir.toAbsolutePath()+":/work:rw",
                "-w","/work",
                image,"sh","-lc",
                "timeout "+compileTimeoutSec+"s javac Main.java && timeout "+runTimeoutSec+"s java Main"

        };

        Process p = new ProcessBuilder(cmd).redirectErrorStream(true).start();
        String output = readWithCap(p.getInputStream(), 64*1024);
        int exit = p.waitFor();

        ExecutionResultDTO dto = switch (exit) {
            case 0   -> new ExecutionResultDTO(output, null, "SUCCESS", null);
            case 124 -> new ExecutionResultDTO(null, "[timeout]", "TIMEOUT", null);
            case 137,143 -> new ExecutionResultDTO(null, "[killed/limits]", "KILLED", null);
            default  -> new ExecutionResultDTO(null, output, "FAILURE", null);
        };

        cleanup(jobDir);
        return dto;
    }

    private static String readWithCap(InputStream in, int cap) throws IOException {
        ByteArrayOutputStream buf = new ByteArrayOutputStream();
        byte[] b = new byte[4096]; int r;
        while ((r=in.read(b))!=-1) {
            if (buf.size()+r>cap) { buf.write(b,0,cap-buf.size()); buf.write("\n[truncated]\n".getBytes()); break; }
            buf.write(b,0,r);
        }
        return buf.toString();
    }

    private static void cleanup(Path dir) {
        try {
            if (!Files.exists(dir)) return;
            Files.walk(dir).sorted((a,b)->b.getNameCount()-a.getNameCount())
                    .forEach(p -> { try { Files.deleteIfExists(p);} catch(Exception ignored){} });
        } catch (Exception ignored) {}
    }
}