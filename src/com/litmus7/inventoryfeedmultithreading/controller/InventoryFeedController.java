package com.litmus7.inventoryfeedmultithreading.controller;


import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import com.litmus7.inventoryfeedmultithreading.constant.Constant;
import com.litmus7.inventoryfeedmultithreading.constant.LoggerConstants;
import com.litmus7.inventoryfeedmultithreading.dto.Response;
import com.litmus7.inventoryfeedmultithreading.service.InventoryFeedService;
import com.litmus7.inventoryfeedmultithreading.util.ErrorMessageUtil;
import com.litmus7.inventoryfeedmultithreading.util.FileProcessorUtil;


public class InventoryFeedController {
	
	private static final Logger logger = LogManager.getLogger(InventoryFeedController.class);
	
	
	
	InventoryFeedService inventoryService =new InventoryFeedService();
	
	public Response<Integer> csvtoDB(URI folder)  {


	    logger.trace(LoggerConstants.ENTER_METHOD_LOG_MESSAGE, "csvtoDB()");
	    Path folderPath = Paths.get(folder);


	    AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failureCount = new AtomicInteger(0);
        
        List<Thread> threads = new ArrayList<>();

	    try (Stream<Path> paths = Files.list(folderPath)) {
	        logger.info("Scanning folder for files: {}", folderPath);

	        for (Path file : (Iterable<Path>) paths.filter(Files::isRegularFile)::iterator) {
	        	
	        	FileProcessorUtil task = new FileProcessorUtil(file, successCount, failureCount, inventoryService);
	        	

	        	 Thread thread = new Thread(task, "FileProcessor-" + file.getFileName().toString());
	             threads.add(thread);
	             thread.start();
	             
	             logger.debug("Started thread {} for file {}", thread.getName(), file.getFileName().toString());   
	        }
	        
	        for (Thread thread : threads) {
	            try {
	                thread.join();
	                logger.debug("Thread {} completed", thread.getName());
	            } catch (InterruptedException e) {
	                logger.error("Thread interrupted while waiting: {}", thread.getName(), e);
	                Thread.currentThread().interrupt();
	            }
	        }
	        if (successCount.get() > 0 && failureCount.get() == 0) {
	            logger.info("All files processed successfully. Total = {}", successCount);
	            return new Response<>(Constant.SUCCESS, "All files processed successfully", successCount.get());

	        } else if (successCount.get() > 0) {
	            logger.warn("Partial success. Success = {}, Failures = {}", successCount, failureCount);
	            return new Response<>(Constant.PARTIAL_SUCCESS,
	                    "Processed " + successCount.get() + " files successfully, " + failureCount.get() + " failed",
	                    successCount.get());

	        } else if (successCount.get() == 0) {
	            logger.error("No files processed successfully");
	            return new Response<>(Constant.FAILURE, "No files processed successfully", successCount.get());
	        }
	    } catch (Exception e) {
	        logger.error("Unexpected error while scanning folder: {}", e.getMessage());
	        return new Response<>(Constant.FAILURE, ErrorMessageUtil.getErrorMessage("APP-500"), successCount.get());
	    } finally {
	        logger.trace(LoggerConstants.EXIT_METHOD_LOG_MESSAGE, "csvtoDB()");
	    }
		return null;
	}
}


