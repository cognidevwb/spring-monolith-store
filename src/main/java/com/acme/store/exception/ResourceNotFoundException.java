package com.acme.store.exception;

/** Thrown when a lookup by id/sku across ANY domain finds nothing. */
public class ResourceNotFoundException extends RuntimeException {

    public ResourceNotFoundException(String resource, Object id) {
        super("no " + resource + " " + id);
    }
}
