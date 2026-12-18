package org.hack4impact.api.joinrequests

import org.springframework.scheduling.annotation.Scheduled
import org.springframework.stereotype.Component

@Component
class JoinRequestCleanup(private val requests: JoinRequestRepository) {
	@Scheduled(cron = "@daily")
	fun deleteOldRejections() {
		requests.deleteOldRejections()
	}
}
