/**
 * This Source Code Form is subject to the terms of the Mozilla Public License,
 * v. 2.0. If a copy of the MPL was not distributed with this file, You can
 * obtain one at http://mozilla.org/MPL/2.0/. OpenMRS is also distributed under
 * the terms of the Healthcare Disclaimer located at http://openmrs.org/license.
 *
 * Copyright (C) OpenMRS Inc. OpenMRS is a registered trademark and the OpenMRS
 * graphic logo is a trademark of OpenMRS Inc.
 */
package org.openmrs.module.datafilter.web;

import org.openmrs.api.LocationService;
import org.openmrs.api.context.Context;
import org.openmrs.module.datafilter.impl.api.DataFilterService;
import org.openmrs.module.datafilter.web.dto.LocationDto;
import org.openmrs.module.webservices.rest.web.v1_0.controller.MainResourceController;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;

import org.openmrs.User;
import org.openmrs.api.UserService;
import org.openmrs.module.webservices.rest.web.RestConstants;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

@Controller
@RequestMapping(value = "/rest/" + RestConstants.VERSION_1 + "/datafilter/user")
public class DataFilterEntityBasisController extends MainResourceController {
	
	DataFilterService dataFilterService = Context.getRegisteredComponents(DataFilterService.class).get(0);
	
	@Autowired
	LocationService locationService;
	
	@Autowired
	UserService userService;
	
	@PostMapping("/assign/locations/{userUuid}")
	public ResponseEntity<?> updateUserLocations(@PathVariable("userUuid") String userUuid,
	        @RequestBody Map<String, List<String>> payload) {
		if (payload == null || !payload.containsKey("locations")) {
			return ResponseEntity.badRequest().body("Error: Request body must contain a 'locations' array.");
		}
		List<String> locationUuids = payload.get("locations");
		try {
			User user = userService.getUserByUuid(userUuid);
			if (user == null) {
				return ResponseEntity.badRequest().body("Error: User not found with UUID: " + userUuid);
			}
			Integer userId = user.getUserId();
			List<Integer> locationIds = locationUuids.stream()
			        .map(uuid -> locationService.getLocationByUuid(uuid).getLocationId()).collect(Collectors.toList());
			String entityType = "org.openmrs.User";
			String basisType = "org.openmrs.Location";
			dataFilterService.saveEntityBasisMappings(userId, entityType, locationIds, basisType,
			    Context.getAuthenticatedUser());
			return ResponseEntity
			        .ok("Successfully updated " + locationIds.size() + " location mappings for user " + user.getUsername());
		}
		catch (NullPointerException e) {
			return ResponseEntity.badRequest().body("Error: One of the provided location UUIDs was not found.");
		}
		catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
			        .body("An unexpected error occurred: " + e.getMessage());
		}
	}
	
	@GetMapping("/list/locations/{userUuid}")
	public ResponseEntity<?> getUserLocations(@PathVariable("userUuid") String userUuid) {
		try {
			User user = userService.getUserByUuid(userUuid);
			if (user == null) {
				return ResponseEntity.badRequest().body("Error: User not found with UUID: " + userUuid);
			}
			Integer userId = user.getUserId();
			
			String entityType = "org.openmrs.User";
			String basisType = "org.openmrs.Location";
			
			List<Integer> locationIds = dataFilterService.getEntityBasisMappings(userId, entityType, basisType);
			
			List<LocationDto> transformedLocationObjects = locationIds.stream().map(locationService::getLocation)
			        .filter(Objects::nonNull)
			        .map(loc -> new LocationDto(loc.getUuid(), loc.getDisplayString(), loc.getName()))
			        .collect(Collectors.toList());
			return ResponseEntity.ok(transformedLocationObjects);
		}
		catch (Exception e) {
			return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
			        .body("An unexpected error occurred: " + e.getMessage());
		}
	}
}
