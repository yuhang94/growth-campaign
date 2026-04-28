package io.growth.platform.campaign.infrastructure.persistence.repository;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import io.growth.platform.campaign.domain.model.CampaignEventConsumeLog;
import io.growth.platform.campaign.domain.repository.CampaignEventConsumeLogRepository;
import io.growth.platform.campaign.infrastructure.persistence.converter.CampaignEventConsumeLogConverter;
import io.growth.platform.campaign.infrastructure.persistence.dataobject.CampaignEventConsumeLogDO;
import io.growth.platform.campaign.infrastructure.persistence.mapper.CampaignEventConsumeLogMapper;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public class CampaignEventConsumeLogRepositoryImpl implements CampaignEventConsumeLogRepository {

    private final CampaignEventConsumeLogMapper mapper;
    private final CampaignEventConsumeLogConverter converter = CampaignEventConsumeLogConverter.INSTANCE;

    public CampaignEventConsumeLogRepositoryImpl(CampaignEventConsumeLogMapper mapper) {
        this.mapper = mapper;
    }

    @Override
    public void insert(CampaignEventConsumeLog consumeLog) {
        CampaignEventConsumeLogDO dataObject = converter.toDataObject(consumeLog);
        mapper.insert(dataObject);
        consumeLog.setId(dataObject.getId());
    }

    @Override
    public void update(CampaignEventConsumeLog consumeLog) {
        mapper.updateById(converter.toDataObject(consumeLog));
    }

    @Override
    public Optional<CampaignEventConsumeLog> findBySourceTopicAndEventId(String sourceTopic, String eventId) {
        LambdaQueryWrapper<CampaignEventConsumeLogDO> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(CampaignEventConsumeLogDO::getSourceTopic, sourceTopic)
                .eq(CampaignEventConsumeLogDO::getEventId, eventId);
        return Optional.ofNullable(mapper.selectOne(wrapper)).map(converter::toDomain);
    }
}
