package org.hack4impact.api

import org.postgresql.util.PSQLException
import org.slf4j.LoggerFactory
import org.springframework.dao.DataIntegrityViolationException
import org.springframework.http.HttpStatus
import org.springframework.http.ProblemDetail
import org.springframework.web.bind.annotation.ExceptionHandler
import org.springframework.web.bind.annotation.RestControllerAdvice

@RestControllerAdvice
class ApiErrors {
	private val log = LoggerFactory.getLogger(javaClass)

	@ExceptionHandler
	fun integrity(e: DataIntegrityViolationException): ProblemDetail {
		log.info("Integrity violation: {}", e.mostSpecificCause.message)
		val error = (e.mostSpecificCause as? PSQLException)?.serverErrorMessage
		val problem = when (error?.sqlState) {
			"23502", "23514" -> ProblemDetail.forStatusAndDetail(
				HttpStatus.BAD_REQUEST,
				"It breaks one of the database's rules.",
			)
			else -> ProblemDetail.forStatusAndDetail(
				HttpStatus.CONFLICT,
				"It already exists, overlaps another, or is still in use.",
			)
		}
		val constraint: String? = error?.constraint
		if (constraint != null) {
			problem.setProperty("constraint", constraint)
		}
		return problem
	}
}
