import { Component, OnInit } from '@angular/core';
import { ActivatedRoute, Router } from '@angular/router';
import { OffersService } from '../../../services/offers.service';
import { MyOffer } from '../../../models/my-offer.model';

@Component({
  selector: 'app-create-offer',
  templateUrl: './create-offer.component.html',
  styleUrls: ['./create-offer.component.css']
})
export class CreateOfferComponent implements OnInit {

  projectId!: number;

  offer: MyOffer = {
    projectId: 0,
    freelancerId: 1, // temporaire
    message: '',
    price: 0,
    status: 'PENDING',
    duration: 0
  };

  constructor(
    private route: ActivatedRoute,
    private router: Router,
    private offersService: OffersService
  ) {}

  ngOnInit(): void {
    this.projectId = Number(this.route.snapshot.paramMap.get('projectId'));
    this.offer.projectId = this.projectId;
  }

  submitOffer(): void {
    this.offersService.createOffer(this.offer).subscribe({
      next: () => {
        this.router.navigate(['/my-offers']);
      },
      error: () => {
        alert('Failed to submit offer');
      }
    });
  }
}
