package com.bankx.transfer.account.application.service;

import com.bankx.transfer.account.application.dto.request.MovementPatchRequest;
import com.bankx.transfer.account.application.dto.response.MovementResponse;
import com.bankx.transfer.account.application.dto.response.PageResponse;
import com.bankx.transfer.account.application.mapper.MovementMapper;
import com.bankx.transfer.account.domain.entity.Movement;
import com.bankx.transfer.account.domain.exception.BusinessException;
import com.bankx.transfer.account.domain.exception.ErrorCode;
import com.bankx.transfer.account.domain.repository.MovementRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Default implementation of {@link MovementService}.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class MovementServiceImpl implements MovementService {

    private final MovementRepository movementRepository;

    /**
     * {@inheritDoc}
     */
    @Override
    public MovementResponse findById(Long id) {
        return MovementMapper.toResponse(getMovement(id));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    public PageResponse<MovementResponse> findAll(String accountNumber, Pageable pageable) {
        Page<Movement> page = accountNumber == null || accountNumber.isBlank()
                ? movementRepository.findAll(pageable) : movementRepository.findByAccountNumber(accountNumber, pageable);

        return PageResponse.from(page.map(MovementMapper::toResponse));
    }

    /**
     * {@inheritDoc}
     */
    @Override
    @Transactional
    public MovementResponse patch(Long id, MovementPatchRequest request) {
        Movement movement = getMovement(id);

        movement.setDescription(request.description());
        return MovementMapper.toResponse(movementRepository.saveAndFlush(movement));
    }

    private Movement getMovement(Long id) {
        return movementRepository.findWithAccountsById(id)
                .orElseThrow(() -> new BusinessException(ErrorCode.MOVEMENT_NOT_FOUND));
    }
}
