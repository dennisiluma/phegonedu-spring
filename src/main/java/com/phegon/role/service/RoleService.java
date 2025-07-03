package com.phegon.role.service;

import com.phegon.response.Response;
import com.phegon.role.dto.RoleDTO;

import java.util.List;

public interface RoleService {

    Response<RoleDTO> createRole(RoleDTO roleDTO);

    Response<RoleDTO> updateRole(RoleDTO roleDTO);

    Response<RoleDTO> getRoleById(Long id);

    Response<List<RoleDTO>> getAllRoles();

    Response<?> deleteRole(Long id);

}