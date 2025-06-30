package com.phegonedu.role.service;

import com.phegonedu.response.Response;
import com.phegonedu.role.dto.RoleDTO;

import java.util.List;

public interface RoleService {

    Response<RoleDTO> createRole(RoleDTO roleDTO);

    Response<RoleDTO> updateRole(RoleDTO roleDTO);

    Response<RoleDTO> getRoleById(Long id);

    Response<List<RoleDTO>> getAllRoles();

    Response<?> deleteRole(Long id);

}