package co.com.coexito.bupas.data.remote.mapper

import co.com.coexito.bupas.data.remote.dto.BranchResponseDto
import co.com.coexito.bupas.data.remote.dto.ValidateSessionResponseDto
import co.com.coexito.bupas.domain.shared.CediBranch
import co.com.coexito.bupas.domain.shared.OrderCreationSessionContext

fun ValidateSessionResponseDto.toDomain(): OrderCreationSessionContext = OrderCreationSessionContext(
    username = user?.username.orEmpty(),
    fullName = user?.fullName.orEmpty(),
    email = user?.email.orEmpty(),
    sellerId = user?.sellerId,
    sellerCode = user?.sellerCode,
    branchCodes = user?.branchCode.orEmpty(),
    roles = user?.roles.orEmpty()
)

fun BranchResponseDto.toDomain(): CediBranch = CediBranch(
    id = id ?: 0L,
    code = code.orEmpty(),
    branchName = branchName.orEmpty(),
    cityCode = cityCode.orEmpty(),
    branchType = branchType.orEmpty()
)
