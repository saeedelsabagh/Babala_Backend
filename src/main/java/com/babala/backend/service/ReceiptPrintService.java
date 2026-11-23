package com.babala.backend.service;
import com.babala.backend.entity.ReceiptPrint;
import com.babala.backend.repository.*;
import com.babala.backend.exception.ResourceNotFoundException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service @RequiredArgsConstructor
public class ReceiptPrintService {
 private final CurrentUserService current;
 private final MerchantRepository merchants;
 private final OrderRepository orders;
 private final DeliveryRequestService deliveries;
 private final ReceiptPrintRepository prints;
 @Transactional public void confirm(String kind,Long source){
  Long merchant=current.merchant().getId();merchants.lockForReceiptPrint(merchant).orElseThrow();
  if(kind.equals("ORDER"))orders.findByIdAndMerchantId(source,merchant).orElseThrow(()->new ResourceNotFoundException("Order not found"));
  else deliveries.incomingById(source);
  String id=merchant+":"+kind+":"+source;
  if(prints.existsById(id))return;
  var record=new ReceiptPrint();record.setId(id);record.setMerchantId(merchant);record.setKind(kind);record.setSourceId(source);prints.save(record);
 }
}
