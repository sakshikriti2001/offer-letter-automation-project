package com.oit.skillportal.service;

import com.oit.skillportal.dto.OfferFileMetadataDto;
import com.oit.skillportal.entity.OfferFileMetadata;
import com.oit.skillportal.repository.OfferFileMetadataRepository;
import lombok.AllArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;

@AllArgsConstructor
@Service
@Slf4j
public class OfferFileMetadataService {
    private OfferFileMetadataRepository metadataRepository;
    private ModelMapper modelMapper;

    // Add methods to handle OfferFileMetadata operations, such as saving, updating, deleting, etc.
    public void saveMetadata(OfferFileMetadataDto metadata) {
        log.info("Saving OfferFileMetadata: {}", metadata);
        OfferFileMetadata offerFileMetadata = modelMapper.map(metadata, OfferFileMetadata.class);
        metadataRepository.save(offerFileMetadata);
    }

}

