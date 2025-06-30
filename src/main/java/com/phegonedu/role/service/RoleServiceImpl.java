package com.phegonedu.role.service;

import com.phegonedu.exceptions.BadRequestException;
import com.phegonedu.exceptions.NotFoundException;
import com.phegonedu.response.Response;
import com.phegonedu.role.dto.RoleDTO;
import com.phegonedu.role.entity.Role;
import com.phegonedu.role.repo.RoleRepository;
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
        // Check if a role with the same name already exists
        if (roleRepository.findByName(roleDTO.getName()).isPresent()) {
            throw new BadRequestException("Role with name " + roleDTO.getName() + " already exists");
        }

        // Convert DTO to entity
        Role role = modelMapper.map(roleDTO, Role.class);

        // Save the role
        Role savedRole = roleRepository.save(role);

        // Convert the saved entity back to DTO
        RoleDTO savedRoleDTO = modelMapper.map(savedRole, RoleDTO.class);

        return Response.<RoleDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Role created successfully")
                .data(savedRoleDTO)
                .build();
    }

    @Override
    public Response<RoleDTO> updateRole(RoleDTO roleDTO) {
        // Find the role by ID
        Role role = roleRepository.findById(roleDTO.getId())
                .orElseThrow(() -> new NotFoundException("Role not found"));

        // Update the role name
        role.setName(roleDTO.getName());

        // Save the updated role
        Role updatedRole = roleRepository.save(role);

        // Convert the updated entity back to DTO
        RoleDTO updatedRoleDTO = modelMapper.map(updatedRole, RoleDTO.class);

        return Response.<RoleDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Role updated successfully")
                .data(updatedRoleDTO)
                .build();
    }

    @Override
    public Response<RoleDTO> getRoleById(Long id) {
        // Find the role by ID
        Role role = roleRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Role not found with ID: " + id));

        // Convert the entity to DTO
        RoleDTO roleDTO = modelMapper.map(role, RoleDTO.class);

        return Response.<RoleDTO>builder()
                .statusCode(HttpStatus.OK.value())
                .message("Role retrieved successfully")
                .data(roleDTO)
                .build();
    }

    @Override
    public Response<List<RoleDTO>> getAllRoles() {
        // Fetch all roles
        List<Role> roles = roleRepository.findAll();

        // Convert entities to DTOs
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

        // Check if the role exists

        if (!roleRepository.existsById(id)) {
            throw new NotFoundException("Role not found with ID: " + id);
        }

        // Delete the role
        roleRepository.deleteById(id);

        return Response.builder()
                .statusCode(HttpStatus.OK.value())
                .message("Role Deleted Successfully")
                .build();
    }

}