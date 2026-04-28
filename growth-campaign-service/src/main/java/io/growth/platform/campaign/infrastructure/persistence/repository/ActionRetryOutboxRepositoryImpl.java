package io.growth.platform.campaign.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.growth.platform.campaign.domain.model.ActionRetryOutbox;
import io.growth.platform.campaign.domain.repository.ActionRetryOutboxRepository;
import io.growth.platform.campaign.infrastructure.persistence.converter.ActionRetryOutboxConverter;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.ActionRetryOutboxDO;
import io.growth.platform.campaign.infrastructure.persistence.mapper.ActionRetryOutboxMapper;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;

@Repository
public class ActionRetryOutboxRepositoryImpl implements ActionRetryOutboxRepository {

    private final ActionRetryOutboxMapper mapper;
    private final ActionRetryOutboxConverter converter = ActionRetryOutboxConverter.INSTANCE;

    public ActionRetryOutboxRepositoryImpl(ActionRetryOutboxMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void insert(ActionRetryOutbox outbox) {
        ActionRetryOutboxDO dataObject = converter.toDataObject(outbox);
        mapper.insert(dataObject);
        outbox.setId(dataObject.getId());
    }

    @Override
    public void update(ActionRetryOutbox outbox) {
        mapper.updateById(converter.toDataObject(outbox));
    }

    @Override
    public Optional<ActionRetryOutbox> findByDispatchId(String dispatchId) {
        LambdaQueryWrapper<ActionRetryOutboxDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ActionRetryOutboxDO::getDispatchId, dispatchId);
        return Optional.ofNullable(mapper.selectOne(wrapper)).map(converter::toDomain);
    }

    @Override
    public List<ActionRetryOutbox> findDispatchable(LocalDateTime now, int limit) {
        LambdaQueryWrapper<ActionRetryOutboxDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ActionRetryOutboxDO::getStatus, "PENDING")
                .and(q -> q.isNull(ActionRetryOutboxDO::getNextRetryTime)
                        .or()
                        .le(ActionRetryOutboxDO::getNextRetryTime, now))
                .orderByAsc(ActionRetryOutboxDO::getNextRetryTime)
                .orderByAsc(ActionRetryOutboxDO::getId)
                .last("limit " + limit);
        return mapper.selectList(wrapper).stream().map(converter::toDomain).toList();
    }

    @Override
    public List<ActionRetryOutbox> findByExecutionId(Long executionId) {
        LambdaQueryWrapper<ActionRetryOutboxDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ActionRetryOutboxDO::getExecutionId, executionId)
                .orderByAsc(ActionRetryOutboxDO::getStepNo)
                .orderByAsc(ActionRetryOutboxDO::getId);
        return mapper.selectList(wrapper).stream().map(converter::toDomain).toList();
    }
}
