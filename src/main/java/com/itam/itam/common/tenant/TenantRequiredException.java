package com.itam.itam.common.tenant;

public class TenantRequiredException extends RuntimeException {

  public TenantRequiredException(String message) {
    super(message);
  }
}
