package com.babala.backend.printing;
import lombok.RequiredArgsConstructor;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.context.SecurityContextHolder;
@RestController @RequiredArgsConstructor
public class PrintController {
 private final PrintCredentials credentials;
 private final PrintJobs jobs;
 private PrintContracts.Device device(){return (PrintContracts.Device)SecurityContextHolder.getContext().getAuthentication().getPrincipal();}
 @PostMapping("/api/merchant/print-device") @PreAuthorize("hasRole('MERCHANT')") public PrintContracts.Tokens register(@Valid @RequestBody PrintContracts.Registration input){return credentials.register(input.name());}
 @DeleteMapping("/api/merchant/print-device") @PreAuthorize("hasRole('MERCHANT')") public void revoke(){credentials.revoke();}
 @PostMapping("/api/print-agent/refresh") public PrintContracts.Tokens refresh(@Valid @RequestBody PrintContracts.Refresh input){return credentials.refresh(input);}
 @GetMapping("/api/print-agent/sync") public PrintContracts.Sync sync(){return jobs.sync(device());}
 @GetMapping("/api/print-agent/jobs/{id}") public PrintContracts.Job status(@PathVariable String id){return jobs.status(device(),id);}
 @PostMapping("/api/print-agent/jobs/{id}/claim") public PrintContracts.Claim claim(@PathVariable String id){return jobs.claim(device(),id);}
 @PostMapping("/api/print-agent/jobs/{id}/begin") public PrintContracts.Job begin(@PathVariable String id,@Valid @RequestBody PrintContracts.Lease input){return jobs.begin(device(),id,input.lease());}
 @PostMapping("/api/print-agent/jobs/{id}/result") public PrintContracts.Job result(@PathVariable String id,@Valid @RequestBody PrintContracts.Result input){return jobs.result(device(),id,input);}
}
