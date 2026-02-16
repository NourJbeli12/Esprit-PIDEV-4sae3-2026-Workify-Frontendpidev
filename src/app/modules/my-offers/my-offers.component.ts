import { Component, OnInit } from '@angular/core';
import { OffersService } from '../../services/offers.service';
import { MyOffer } from '../../models/my-offer.model';

@Component({
  selector: 'app-my-offers',
  templateUrl: './my-offers.component.html',
  styleUrl: './my-offers.component.css',
})
export class MyOffersComponent implements OnInit {
  offers: MyOffer[] = [];
  filteredOffers: MyOffer[] = [];
  isLoading = true;
  error: string | null = null;

  // Filter values
  searchQuery = '';
  selectedBudget = 'All Budgets';
  selectedCategory = 'All Categories';

  // Statistics
  activeOffers = 0;
  totalEarnings = 0;
  pendingProposals = 0;

  // Modal properties
  isModalOpen = false;
  selectedOffer: MyOffer | null = null;
  isConfirming = false;
  modalAction: 'accept' | 'reject' | null = null;

  constructor(private offersService: OffersService) {}

  ngOnInit(): void {
    this.loadOffers();
  }

  loadOffers(): void {
    this.isLoading = true;
    this.error = null;

    this.offersService.getAllOffers().subscribe({
      next: (data: MyOffer[]) => {
        this.offers = data;
        this.filteredOffers = data;
        this.calculateStatistics();
        this.isLoading = false;
      },
      error: (err) => {
        this.error = 'Failed to load offers. Please try again later.';
        console.error('Error loading offers:', err);
        this.isLoading = false;
      },
    });
  }

  calculateStatistics(): void {
    this.activeOffers = this.offers.length;
    this.totalEarnings = this.offers.reduce((sum, offer) => {
      return sum + (offer.price || 0);
    }, 0);
    this.pendingProposals = this.offers.filter(
      (o) => o.status === 'PENDING',
    ).length;
  }

  applyFilters(): void {
    let filtered = this.offers;

    // Apply search filter
    if (this.searchQuery.trim()) {
      filtered = filtered.filter((offer) =>
        offer.message.toLowerCase().includes(this.searchQuery.toLowerCase()),
      );
    }

    // Apply budget filter
    if (this.selectedBudget !== 'All Budgets') {
      filtered = filtered.filter((offer) => {
        if (!offer.price) return false;
        if (this.selectedBudget === 'Under $500') return offer.price < 500;
        if (this.selectedBudget === '$500 - $2000')
          return offer.price >= 500 && offer.price <= 2000;
        if (this.selectedBudget === '$2000+') return offer.price > 2000;
        return true;
      });
    }

    this.filteredOffers = filtered;
  }

  onSearchChange(query: string): void {
    this.searchQuery = query;
    this.applyFilters();
  }

  onBudgetChange(budget: string): void {
    this.selectedBudget = budget;
    this.applyFilters();
  }

  onCategoryChange(category: string): void {
    this.selectedCategory = category;
    this.applyFilters();
  }

  acceptOffer(offerId: number | undefined): void {
    if (!offerId) return;

    const offer = this.offers.find((o) => o.id === offerId);
    if (offer) {
      this.selectedOffer = offer;
      this.modalAction = 'accept';
      this.isModalOpen = true;
    }
  }

  rejectOffer(offerId: number | undefined): void {
    if (!offerId) return;

    const offer = this.offers.find((o) => o.id === offerId);
    if (offer) {
      this.selectedOffer = offer;
      this.modalAction = 'reject';
      this.isModalOpen = true;
    }
  }

  closeModal(): void {
    this.isModalOpen = false;
    this.selectedOffer = null;
    this.modalAction = null;
    this.isConfirming = false;
  }

  confirmAction(): void {
    if (!this.selectedOffer || !this.modalAction) return;

    this.isConfirming = true;

    const action =
      this.modalAction === 'accept'
        ? this.offersService.acceptOffer(this.selectedOffer.id!)
        : this.offersService.rejectOffer(this.selectedOffer.id!);

    action.subscribe({
      next: (updatedOffer) => {
        const index = this.offers.findIndex(
          (o) => o.id === this.selectedOffer!.id,
        );
        if (index > -1) {
          this.offers[index] = updatedOffer;
          this.applyFilters();
          this.calculateStatistics();
        }
        this.closeModal();
        this.isConfirming = false;
      },
      error: (err) => {
        console.error(`Error ${this.modalAction}ing offer:`, err);
        this.isConfirming = false;
      },
    });
  }

  getStatusColor(status: string | undefined): string {
    switch (status) {
      case 'ACCEPTED':
        return 'bg-green-50 text-green-700 border-green-200';
      case 'REJECTED':
        return 'bg-red-50 text-red-700 border-red-200';
      case 'PENDING':
      default:
        return 'bg-cyan-50 text-cyan-700 border-cyan-200';
    }
  }

  formatDate(dateString: string | undefined): string {
    if (!dateString) return 'N/A';
    const date = new Date(dateString);
    const now = new Date();
    const diffTime = Math.abs(now.getTime() - date.getTime());
    const diffDays = Math.ceil(diffTime / (1000 * 60 * 60 * 24));

    if (diffDays === 0) return 'Today';
    if (diffDays === 1) return 'Yesterday';
    if (diffDays < 7) return `${diffDays} days ago`;
    if (diffDays < 30) return `${Math.floor(diffDays / 7)} weeks ago`;
    return `${Math.floor(diffDays / 30)} months ago`;
  }
}
