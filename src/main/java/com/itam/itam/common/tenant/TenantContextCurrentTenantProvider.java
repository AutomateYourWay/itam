package com.itam.itam.common.tenant;

import java.util.UUID;
import org.springframework.stereotype.Component;

@Component("currentTenantProvider")
public class TenantContextCurrentTenantProvider implements CurrentTenantProvider {

  @Override
  public UUID requireTenantId() {
    return TenantContext.requireTenantId();
  }
}
