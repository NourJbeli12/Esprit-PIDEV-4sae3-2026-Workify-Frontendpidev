import { Component, OnInit } from '@angular/core';
import { FormationService, Certificate } from '../../formation/formation.service';
import { AuthService } from '../../../../core/services/auth.service';

@Component({
    selector: 'app-my-certificates',
    standalone: false,
    templateUrl: './my-certificates.component.html',
    styleUrls: ['./my-certificates.component.scss']
})
export class MyCertificatesComponent implements OnInit {
    certificates: Certificate[] = [];
    loading = true;
    userId: string | null = null;

    constructor(
        private formationService: FormationService,
        private authService: AuthService
    ) { }

    ngOnInit(): void {
        this.userId = this.authService.getUserId();
        if (this.userId) {
            this.loadCertificates();
        } else {
            this.loading = false;
        }
    }

    loadCertificates(): void {
        if (!this.userId) return;
        this.formationService.getUserCertificates(this.userId).subscribe({
            next: (data: Certificate[]) => {
                this.certificates = data;
                this.loading = false;
            },
            error: (err: any) => {
                console.error('Error loading certificates', err);
                this.loading = false;
            }
        });
    }

    downloadCertificate(cert: Certificate): void {
        // In a real app, this might open a PDF generator or download a PDF file from the server.
        // For now, we'll just show an alert.
        alert('Preparing your PDF certificate for: ' + cert.formation.title);
    }

    shareCertificate(cert: Certificate): void {
        // Logic to share on LinkedIn or social media
        alert('Sharing certificate to LinkedIn...');
    }
}
