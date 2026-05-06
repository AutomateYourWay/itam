package com.itam.itam.tenant;

import com.itam.itam.tenant.dto.TenantRequest;
import com.itam.itam.tenant.dto.TenantResponse;
import java.util.List;
import java.util.UUID;

public interface TenantService {

  List<TenantResponse> list();

  TenantResponse get(UUID id);

  TenantResponse create(TenantRequest request);

  TenantResponse update(UUID id, TenantRequest request);

  void delete(UUID id);
}
