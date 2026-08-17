package demo.boot.job.admin;

import java.util.Arrays;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import demo.boot.job.AdminJob;

@Component
public class AdminJobRunner implements CommandLineRunner {

    @Autowired
    private List<AdminJob> jobs;

    @Override
    public void run(String... args) {

        Optional<String> jobName = Arrays.stream(args)
                .filter(arg -> arg.startsWith("--job="))
                .map(arg -> arg.split("=")[1])
                .findFirst();

        if (jobName.isPresent()) {

            for (AdminJob job : jobs) {

                if (job.getName().equals(jobName.get())) {

                    System.out.println("Running job: " + jobName.get());

                    job.run();

                    System.out.println("Job completed");

                    System.exit(0);
                }
            }

            System.out.println("Job not found!");
            System.exit(1);
        }
    }
}