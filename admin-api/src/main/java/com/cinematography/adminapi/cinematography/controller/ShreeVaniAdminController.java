package com.cinematography.adminapi.cinematography.controller;

import java.nio.charset.StandardCharsets;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Optional;

import org.jspecify.annotations.NonNull;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.StringUtils;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.Errors;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.cinematography.adminapi.cinematography.dtos.ApiResponseCode;
import com.cinematography.adminapi.cinematography.dtos.ChangePasswordDetails;
import com.cinematography.adminapi.cinematography.dtos.ExpiredPasswordChangeRequest;
import com.cinematography.adminapi.cinematography.dtos.FolderContentDetails;
import com.cinematography.adminapi.cinematography.dtos.FolderDetails;
import com.cinematography.adminapi.cinematography.entities.AdminUserValue;
import com.cinematography.adminapi.cinematography.service.SessionAuthenticationService;
import com.cinematography.adminapi.exception.PasswordExpiryException;
import com.cinematography.core.constants.CommonResponseCodes;
import com.cinematography.core.dto.ApiResponse;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.micrometer.observation.annotation.Observed;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@RestController
@RequestMapping("/admin/users/admin")
@RequiredArgsConstructor
public class ShreeVaniAdminController {

	private final AdminServiceBundle adminServiceBundle;
	private final AdminInfraBundle infra;
	private final AdminValidatorBundle adminValidatorBundle;

    private final com.cinematography.adminapi.cinematography.service.PasswordLoginService passwordLogin;
    public record PasswordRequest(String email,String password,String captchaToken){@Override public String toString(){return "PasswordRequest[redacted]";}}
    @PostMapping("/login")
    public ResponseEntity<?> passwordLogin(@RequestBody PasswordRequest body,HttpServletRequest request,jakarta.servlet.http.HttpServletResponse response){
        var result=passwordLogin.login(body.email(),body.password(),body.captchaToken(),request,response);
        java.util.Map<String,Object> payload=new java.util.HashMap<>();
        payload.put("status",result.status()==200?"SUCCESS":"ERROR");
        payload.put("messages",java.util.List.of(result.message()));
        if(result.token()!=null)payload.put("data",result.token());
        if(result.username()!=null)payload.put("username",result.username());
        return ResponseEntity.status(result.status()).header("Cache-Control","no-store").body(payload);
    }

	@Observed
	@Tag(name = "user-logout", description = "Operations about user logout")
	@PostMapping(value = "/logout", produces = { MediaType.APPLICATION_JSON_VALUE })
	public ResponseEntity<ApiResponse<String>> findUserLogoutDetails(HttpServletRequest request,
			@RequestHeader(value = "Authorization") String authorization, jakarta.servlet.http.HttpServletResponse response) {
		log.info("AdminController findUserLogoutDetails invoked");

		ApiResponse<String> apiRes = new ApiResponse<>();
		List<String> messages = new ArrayList<>();
		try {
			if (!StringUtils.hasText(authorization)) {
				apiRes.setStatus(CommonResponseCodes.WARNING);
				messages.add("Authorization token is required.");
				apiRes.setMessages(messages);
				return new ResponseEntity<>(ApiResponse.warning(null, messages, HttpStatus.OK), HttpStatus.OK);
			} else {
				Jws<Claims> claimsJws = validateAdminToken(authorization);
				Claims claims = claimsJws.getPayload();
                adminServiceBundle.sessions.logout(authorization,response);

				// Extract the username from token claims
				String username = claims.get(ApiResponseCode.USERNAME, String.class);

				// Fetch the user and update logout date
				Optional<AdminUserValue> userValue = adminServiceBundle.adminService.findByUserDetails(username);
				boolean isFindUserDetailsByName = adminServiceBundle.adminService
						.isUserLogoutDateUpdate(userValue.get());

				// If logout date update is successful, set the response
				if (isFindUserDetailsByName) {
					apiRes.setData(authorization);
					apiRes.setStatus(CommonResponseCodes.SUCCESS);
				}

			}

		} catch (Exception e) {
			apiRes.setStatus(CommonResponseCodes.ERROR);
			String errorMsg = "AdminController findUserLogoutDetails error: " + e.getMessage();
			messages.add(errorMsg);
			log.error(errorMsg);
		}

		if (CommonResponseCodes.SUCCESS.equalsIgnoreCase(apiRes.getStatus())) {
			return new ResponseEntity<>(ApiResponse.success(apiRes.getData(), messages, HttpStatus.OK), HttpStatus.OK);
		} else if (CommonResponseCodes.WARNING.equalsIgnoreCase(apiRes.getStatus())) {
			return new ResponseEntity<>(ApiResponse.warning(apiRes.getData(), messages, HttpStatus.OK), HttpStatus.OK);
		} else if (CommonResponseCodes.ERROR.equalsIgnoreCase(apiRes.getStatus())) {
			return new ResponseEntity<>(ApiResponse.error(apiRes.getMessages(), HttpStatus.NOT_FOUND),
					HttpStatus.NOT_FOUND);
		} else {
			return new ResponseEntity<>(ApiResponse.empty(), HttpStatus.OK);
		}
	}

	private Jws<Claims> validateAdminToken(String authorizationHeader) {
		// Extract the token by removing the "Bearer " prefix (first 7 characters)
		if (StringUtils.hasText(authorizationHeader) && authorizationHeader.startsWith(ApiResponseCode.BEARER)) {
			authorizationHeader = authorizationHeader.substring(7); // Remove "Bearer " prefix
		}

		// Validate and parse the token using jwtUtil
		return infra.getJwtUtil().validateToken(authorizationHeader);
	}

	@Observed
	@Tag(name = "folder-management", description = "Operations about folder management")
	@PostMapping(value = "/folders", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<ApiResponse<FolderDetails>> createFolder(
			@RequestBody FolderDetails folderDetails,
			Principal principal) {

		log.info("FileManagementController createFolder invoked");

		ApiResponse<FolderDetails> apiRes = new ApiResponse<>();

		List<String> messages = new ArrayList<>();

		Errors errors = new BeanPropertyBindingResult(
				folderDetails, "folderDetails");

		folderDetails.setFolderId(null);

		adminValidatorBundle.foldersValidator.validate(
				folderDetails, errors);

		if (errors.hasErrors()) {

			List<String> errorMessages = errors.getAllErrors()
					.stream()
					.map(error -> {

						if (error instanceof FieldError fieldError) {

							return fieldError.getField()
									+ ": "
									+ fieldError.getDefaultMessage();
						}

						return error.getObjectName()
								+ ": "
								+ error.getDefaultMessage();

					}).toList();

			messages.addAll(errorMessages);

			return ResponseEntity.badRequest()
					.body(ApiResponse.error(
							messages,
							HttpStatus.BAD_REQUEST));
		}

		try {

			FolderDetails response = adminServiceBundle.fileManagementService
					.createFolder(
							folderDetails,
							principal.getName());

			if (response != null) {

				apiRes.setData(response);

				apiRes.setStatus(CommonResponseCodes.SUCCESS);

				messages.add("Folder created successfully.");

			} else {

				apiRes.setStatus(CommonResponseCodes.WARNING);

				messages.add("Unable to create folder.");
			}

		} catch (IllegalArgumentException ex) {

			messages.add(ex.getMessage());

			return ResponseEntity.badRequest()
					.body(ApiResponse.error(
							messages,
							HttpStatus.BAD_REQUEST));

		} catch (Exception ex) {

			log.error(
					"FileManagementController createFolder error",
					ex);

			messages.add("Unable to process create folder request.");

			return ResponseEntity
					.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(ApiResponse.error(
							messages,
							HttpStatus.INTERNAL_SERVER_ERROR));
		}

		if (CommonResponseCodes.SUCCESS.equalsIgnoreCase(
				apiRes.getStatus())) {

			return new ResponseEntity<>(
					ApiResponse.success(
							apiRes.getData(),
							messages,
							HttpStatus.OK),
					HttpStatus.OK);

		} else if (CommonResponseCodes.WARNING.equalsIgnoreCase(
				apiRes.getStatus())) {

			return new ResponseEntity<>(
					ApiResponse.warning(
							apiRes.getData(),
							messages,
							HttpStatus.OK),
					HttpStatus.OK);
		}

		return new ResponseEntity<>(
				ApiResponse.empty(),
				HttpStatus.OK);
	}

	@Observed
	@Tag(name = "folder-management", description = "Operations about folder management")
	@GetMapping(value = "/tree", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<ApiResponse<List<FolderDetails>>> getAllFolders() {

		log.info("FileManagementController getAllFolders invoked");

		List<String> messages = new ArrayList<>();

		try {

			List<FolderDetails> folders = adminServiceBundle.fileManagementService
					.getAllFolders();

			return ResponseEntity.ok(
					ApiResponse.success(
							folders,
							messages,
							HttpStatus.OK));

		} catch (Exception ex) {

			log.error(
					"FileManagementController getAllFolders error",
					ex);

			messages.add("Unable to retrieve folder details.");

			return ResponseEntity
					.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(ApiResponse.error(
							messages,
							HttpStatus.INTERNAL_SERVER_ERROR));
		}
	}

	@Observed
	@Tag(name = "file-management", description = "Operations about file and folder management")
	@GetMapping(value = "/contents", produces = MediaType.APPLICATION_JSON_VALUE)
	public ResponseEntity<ApiResponse<FolderContentDetails>> getFolderContents(
			@RequestParam(required = false) Long folderId) {

		log.info(
				"FileManagementController getFolderContents {}",
				folderId);

		List<String> messages = new ArrayList<>();

		try {

			FolderContentDetails details = adminServiceBundle.fileManagementService
					.getFolderContents(folderId);

			return ResponseEntity.ok(
					ApiResponse.success(
							details,
							messages,
							HttpStatus.OK));

		} catch (IllegalArgumentException ex) {

			messages.add(ex.getMessage());

			return ResponseEntity
					.status(HttpStatus.NOT_FOUND)
					.body(ApiResponse.error(
							messages,
							HttpStatus.NOT_FOUND));

		} catch (Exception ex) {

			log.error(
					"FileManagementController getFolderContents error",
					ex);

			messages.add("Unable to retrieve folder contents.");

			return ResponseEntity
					.status(HttpStatus.INTERNAL_SERVER_ERROR)
					.body(ApiResponse.error(
							messages,
							HttpStatus.INTERNAL_SERVER_ERROR));
		}
	}

}
