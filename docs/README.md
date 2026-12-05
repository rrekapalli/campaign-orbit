# Campaign Orbit documentation

Working specification for a small marketing and sales execution app.

The original write-up, [CampaignOrbit_Product_Description_and_Feature_Spec.md](CampaignOrbit_Product_Description_and_Feature_Spec.md), is the idea we started from. The documents below are the specification to build. They keep the same promise and drop the parts that would turn a first version into a CRM, an ad platform, or a finance system.

| Document | What it decides |
| --- | --- |
| [01-product-brief.md](01-product-brief.md) | Who it is for, what changed after review, and what ships |
| [02-feature-specification.md](02-feature-specification.md) | Behaviour of each feature |
| [03-architecture.md](03-architecture.md) | Java 25, Spring Boot 4, desk PWA in the jar, field PWA |
| [04-domain-model.md](04-domain-model.md) | Records the app stores |
| [05-api.md](05-api.md) | HTTP API shared by the desk and field apps |
| [06-clients.md](06-clients.md) | Desk and field PWA screens |
| [07-delivery-plan.md](07-delivery-plan.md) | Build order and the definition of done |
| [08-deployment.md](08-deployment.md) | Proxmox, Tailscale, Postgres, and sign-in clients |

## Product in one paragraph

A company plans a campaign, assigns the people who will run it, and gives each person a link and a QR code. When someone opens that link, Campaign Orbit records the visit and can take a lead. When the lead is won, the amount sits on that campaign and that person. Managers see budget, spend, leads, and won value in one place.

Tagline: **Plan. Assign. Share. Measure.**
