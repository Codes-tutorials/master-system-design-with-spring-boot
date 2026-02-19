package com.example.utility.controller;

import com.example.utility.model.Product;
import com.example.utility.service.ProductDataService;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.method.annotation.StreamingResponseBody;

import java.io.OutputStreamWriter;
import java.io.Writer;
import java.nio.charset.StandardCharsets;

/**
 * =====================================================
 * APPROACH 3: STREAMING RESPONSE
 * =====================================================
 * 
 * Streams data directly to the response as it's generated.
 * Uses chunked transfer encoding.
 * 
 * Pros:
 * - Low memory usage (data not held in memory)
 * - Client receives data progressively
 * - Good for very large datasets
 * 
 * Cons:
 * - More complex error handling
 * - Client must handle streaming response
 * - Can't easily get total count upfront
 * 
 * Best for: Large file downloads, data exports, infinite streams
 */
@RestController
@RequestMapping("/api/v1/streaming")
@Tag(name = "3. Streaming", description = "Stream data progressively")
public class StreamingController {

    private static final Logger log = LoggerFactory.getLogger(StreamingController.class);

    private final ProductDataService productDataService;
    private final ObjectMapper objectMapper;

    public StreamingController(ProductDataService productDataService, ObjectMapper objectMapper) {
        this.productDataService = productDataService;
        this.objectMapper = objectMapper;
    }

    /**
     * Stream products as JSON array.
     * 
     * Example: GET /api/v1/streaming/products?count=500
     */
    @GetMapping(value = "/products", produces = MediaType.APPLICATION_JSON_VALUE)
    @Operation(summary = "Stream products (JSON array)", description = "Streams products as a JSON array. Data is sent progressively. "
            +
            "Good for large datasets without holding all in memory.")
    public StreamingResponseBody streamProducts(
            @Parameter(description = "Number of products", example = "500") @RequestParam(defaultValue = "500") int count,
            HttpServletResponse response) {

        log.info("Streaming {} products", count);
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setHeader("Transfer-Encoding", "chunked");

        return outputStream -> {
            Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8);
            writer.write("[");

            for (int i = 1; i <= count; i++) {
                if (i > 1)
                    writer.write(",");
                Product product = productDataService.createProduct(i);
                writer.write(objectMapper.writeValueAsString(product));

                // Flush periodically to send data to client
                if (i % 50 == 0) {
                    writer.flush();
                    log.debug("Flushed {} products", i);
                }
            }

            writer.write("]");
            writer.flush();
            log.info("Completed streaming {} products", count);
        };
    }

    /**
     * Stream products as NDJSON (Newline Delimited JSON).
     * Each line is a separate JSON object.
     * 
     * Example: GET /api/v1/streaming/products/ndjson?count=500
     */
    @GetMapping(value = "/products/ndjson", produces = "application/x-ndjson")
    @Operation(summary = "Stream products (NDJSON)", description = "Streams products as newline-delimited JSON. " +
            "Each line is a complete JSON object. Easy to parse line by line.")
    public StreamingResponseBody streamProductsNdjson(
            @Parameter(description = "Number of products", example = "500") @RequestParam(defaultValue = "500") int count,
            HttpServletResponse response) {

        log.info("Streaming {} products as NDJSON", count);
        response.setContentType("application/x-ndjson");

        return outputStream -> {
            Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8);

            for (int i = 1; i <= count; i++) {
                Product product = productDataService.createProduct(i);
                writer.write(objectMapper.writeValueAsString(product));
                writer.write("\n");

                // Flush each line for real-time streaming
                writer.flush();
            }

            log.info("Completed streaming {} products as NDJSON", count);
        };
    }

    /**
     * Stream products from DB as NDJSON.
     * Example: GET /api/v1/streaming/products/db/ndjson
     */
    @GetMapping(value = "/products/db/ndjson", produces = "application/x-ndjson")
    @Operation(summary = "Stream products from DB (NDJSON)", description = "Streams products from DB using JPA Stream.")
    public StreamingResponseBody streamProductsDbNdjson(HttpServletResponse response) {
        log.info("Streaming products from DB as NDJSON");
        response.setContentType("application/x-ndjson");
        return outputStream -> productDataService.streamProductsToOutput(outputStream, objectMapper);
    }

    @PostMapping("/seed")
    @Operation(summary = "Seed database", description = "Seed database with products.")
    public void seedDatabase(@RequestParam(defaultValue = "1000") int count) {
        productDataService.seedDatabase(count);
    }

    /**
     * Stream products as CSV.
     * 
     * Example: GET /api/v1/streaming/products/csv?count=500
     */
    @GetMapping(value = "/products/csv", produces = "text/csv")
    @Operation(summary = "Stream products (CSV)", description = "Streams products as CSV file. Good for spreadsheet imports.")
    public StreamingResponseBody streamProductsCsv(
            @Parameter(description = "Number of products", example = "500") @RequestParam(defaultValue = "500") int count,
            HttpServletResponse response) {

        log.info("Streaming {} products as CSV", count);
        response.setContentType("text/csv");
        response.setHeader("Content-Disposition", "attachment; filename=\"products.csv\"");

        return outputStream -> {
            Writer writer = new OutputStreamWriter(outputStream, StandardCharsets.UTF_8);

            // Header
            writer.write("id,name,category,price,quantity,description,createdAt\n");

            for (int i = 1; i <= count; i++) {
                Product product = productDataService.createProduct(i);
                writer.write(String.format("%d,\"%s\",\"%s\",%.2f,%d,\"%s\",%s\n",
                        product.getId(),
                        product.getName(),
                        product.getCategory(),
                        product.getPrice(),
                        product.getQuantity(),
                        product.getDescription().replace("\"", "\"\""),
                        product.getCreatedAt()));

                if (i % 100 == 0)
                    writer.flush();
            }

            writer.flush();
            log.info("Completed streaming {} products as CSV", count);
        };
    }
}
