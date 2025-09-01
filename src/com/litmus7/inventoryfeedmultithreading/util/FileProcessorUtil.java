package com.litmus7.inventoryfeedmultithreading.util;


import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.atomic.AtomicInteger;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.litmus7.inventoryfeedmultithreading.exception.ProductServiceException;
import com.litmus7.inventoryfeedmultithreading.service.InventoryFeedService;

public class FileProcessorUtil implements Runnable{
	
	private static final Logger logger = LogManager.getLogger(FileProcessorUtil.class);

	private final Path file;
    private final AtomicInteger successCount;
    private final AtomicInteger failureCount;
    private final InventoryFeedService service;

    public FileProcessorUtil(Path file, AtomicInteger successCount, AtomicInteger failureCount,InventoryFeedService service) {
        this.file = file;
        this.successCount = successCount;
        this.failureCount = failureCount;
        this.service = service;   
}
    @Override
    public void run() {
        String fileName = file.getFileName().toString().toLowerCase();
        logger.debug("Found file: {}", fileName);

        if (!fileName.endsWith(".csv")) {
            handleNonCsv(file, fileName);
            return; 
        }
        try {
            logger.info("Processing file: {}", fileName);
            boolean success = service.writeFromProductFileToDb(file.toString());
            if (success) {
                int count = successCount.incrementAndGet();
                logger.info("File {} processed successfully. SuccessCount = {}", fileName, count);
            } else {
                int count = failureCount.incrementAndGet();
                logger.warn("File {} failed processing. FailureCount = {}", fileName, count);
            }
        } catch (ProductServiceException e) {
            int count = failureCount.incrementAndGet();
            logger.error("ProductServiceException while processing {}: {} (FailureCount = {})",
                         fileName, ErrorMessageUtil.getErrorMessage(e.getErrorCode()), count, e);
        } catch (Exception e) {
            int count = failureCount.incrementAndGet();
            logger.error("Unexpected error while processing {}: {} (FailureCount = {})",
                         fileName, e.getMessage(), count, e);
        }
    }

    private void handleNonCsv(Path file, String fileName) {
        Path baseDir = Paths.get("src/inventory-feed");
        Path targetForErrors = baseDir.resolve("error").resolve(file.getFileName());
        try {
            FileMoverUtil.moveFile(file, targetForErrors, "CSV read failure");
        } catch (IOException e) {
            logger.error("Failed to move non-CSV file {}: {}", fileName, e.getMessage(), e);
        }
        logger.warn("Skipping non-CSV file: {}", fileName);
    }
	
		
	}
