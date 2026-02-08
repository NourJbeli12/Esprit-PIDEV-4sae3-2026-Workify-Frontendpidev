import { Component, OnInit } from '@angular/core';
import { FormBuilder, FormGroup, Validators } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../../core/services/auth.service';

@Component({
  standalone: false,
  selector: 'app-auth-register',
  templateUrl: './auth-register.component.html',
})
export class AuthRegisterComponent implements OnInit {
  currentStep = 1;
  registerForm!: FormGroup;
  isExtracting = false;
  isSubmitting = false;
  error: string | null = null;
  extractedCompetences: string[] = [];
  avatarFile: File | null = null;

  roles = [
    { value: 'FREELANCER', label: 'Freelance', icon: '👤' },
    { value: 'CLIENT', label: 'Client', icon: '💼' },
    { value: 'PARTNER', label: 'Partenaire', icon: '🤝' },
  ];

  constructor(
    private fb: FormBuilder,
    private authService: AuthService,
    private router: Router
  ) { }

  ngOnInit(): void {
    this.registerForm = this.fb.group({
      email: ['', [Validators.required, Validators.email]],
      password: ['', [Validators.required, Validators.minLength(8)]],
      firstName: ['', Validators.required],
      lastName: ['', Validators.required],
      role: ['FREELANCER', Validators.required],
      phone: [''],
      competences: [[]],
    });
  }

  nextStep(): void {
    if (this.currentStep === 1) {
      if (this.registerForm.invalid) return;

      const email = this.registerForm.get('email')?.value;
      this.isSubmitting = true;
      this.error = null;

      this.authService.checkEmail(email).subscribe({
        next: (res) => {
          this.isSubmitting = false;
          if (res.exists) {
            this.error = "Un utilisateur avec cet email existe déjà.";
          } else {
            this.error = null;
            this.currentStep++;
          }
        },
        error: (err) => {
          this.isSubmitting = false;
          this.error = "Impossible de vérifier l'email. Veuillez réessayer.";
        }
      });
      return;
    }

    if (this.currentStep < 3) {
      this.currentStep++;
    }
  }

  prevStep(): void {
    if (this.currentStep > 1) {
      this.currentStep--;
    }
  }

  onAvatarSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    if (input.files && input.files.length > 0) {
      this.avatarFile = input.files[0];
    }
  }

  onFileSelected(event: Event): void {
    const input = event.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file || file.type !== 'application/pdf') {
      this.error = 'Veuillez sélectionner un fichier PDF.';
      return;
    }

    this.isExtracting = true;
    this.error = null;
    const role = this.registerForm.get('role')?.value;
    this.authService.extractCompetences(file, role).subscribe({
      next: (competences) => {
        this.extractedCompetences = competences;
        this.registerForm.patchValue({ competences });
        this.isExtracting = false;
        this.nextStep(); // Move to review step after extraction
      },
      error: (err) => {
        this.error = "Erreur lors de l'analyse du CV. Vous pouvez continuer manuellement.";
        this.isExtracting = false;
      },
    });
  }

  removeCompetence(index: number): void {
    this.extractedCompetences.splice(index, 1);
    this.registerForm.patchValue({ competences: this.extractedCompetences });
  }

  onSubmit(): void {
    if (this.registerForm.invalid) return;
    this.isSubmitting = true;
    this.error = null;

    this.authService.registerUser(this.registerForm.value, this.avatarFile).subscribe({
      next: () => {
        this.isSubmitting = false;
        this.router.navigate(['/auth/login'], { queryParams: { registered: true } });
      },
      error: (err) => {
        this.error = err?.error?.message || 'Une erreur est survenue lors de l\'inscription.';
        this.isSubmitting = false;
      },
    });
  }
}
