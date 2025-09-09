package com.phegon.role.service;

import com.phegon.exceptions.BadRequestException;
import com.phegon.exceptions.NotFoundException;
import com.phegon.response.Response;
import com.phegon.role.dto.RoleDTO;
import com.phegon.role.entity.Role;
import com.phegon.role.repo.RoleRepository;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class RoleServiceImpl implements RoleService {

    private final RoleRepository roleRepository;
    private final ModelMapper modelMapper;

    @Override
    public Response<RoleDTO> createRole(RoleDTO roleDTO) {

        if (roleRepository.findByName(roleDTO.getName()).isPresent()) {
            throw new BadRequestException("Role with name " + roleDTO.getName() + " already exists");
        }

        Role role = modelMapper.map(roleDTO, Role.class);

        Role savedRole = roleRepository.save(role);

        RoleDTO savedRoleDTO = modelMapper.map(savedRole, RoleDTO.class);

        return Response.<RoleDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Role created successfully")
                .data(savedRoleDTO)
                .build();
    }

    @Override
    public Response<RoleDTO> updateRole(RoleDTO roleDTO) {

        Role role = roleRepository.findById(roleDTO.getId())
                .orElseThrow(() -> new NotFoundException("Role not found"));

        role.setName(roleDTO.getName());

        Role updatedRole = roleRepository.save(role);

        RoleDTO updatedRoleDTO = modelMapper.map(updatedRole, RoleDTO.class);

        return Response.<RoleDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Role updated successfully")
                .data(updatedRoleDTO)
                .build();
    }

    @Override
    public Response<RoleDTO> getRoleById(Long id) {

        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Role not found with ID: " + id));

        RoleDTO roleDTO = modelMapper.map(role, RoleDTO.class);

        return Response.<RoleDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Role retrieved successfully")
                .data(roleDTO)
                .build();
    }

    @Override
    public Response<List<RoleDTO>> getAllRoles() {

        List<Role> roles = roleRepository.findAll();

        List<RoleDTO> roleDTOs = roles.stream()
                .map(role -> modelMapper.map(role, RoleDTO.class))
                .collect(Collectors.toList());

        return Response.<List<RoleDTO>>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Roles retrieved successfully")
                .data(roleDTOs)
                .build();
    }

    @Override
    public Response<?> deleteRole(Long id) {

        if (!roleRepository.existsById(id)) {
            throw new NotFoundException("Role not found with ID: " + id);
        }

        roleRepository.deleteById(id);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Role Deleted Successfully")
                .build();
    }
}